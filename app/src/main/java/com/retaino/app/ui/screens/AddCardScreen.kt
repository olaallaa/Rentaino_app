package com.retaino.app.ui.screens

import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material3.AssistChip
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.retaino.app.data.AttachmentKind
import com.retaino.app.ui.components.PrimaryButton
import com.retaino.app.ui.components.rememberMedia
import com.retaino.app.ui.editor.AudioRecorderDialog
import com.retaino.app.ui.editor.FormattingToolbar
import com.retaino.app.ui.editor.Side
import com.retaino.app.ui.editor.SideEditor
import com.retaino.app.viewmodel.CardEditorViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddCardScreen(viewModel: CardEditorViewModel, onBack: () -> Unit) {
    val context = LocalContext.current
    val media = rememberMedia()
    val decks by viewModel.decks.collectAsState()
    val selectedDeck = decks.firstOrNull { it.deck.id == viewModel.deckId }?.deck

    var menu by remember { mutableStateOf(false) }
    var showRecorder by remember { mutableStateOf(false) }
    // Which side a picker / recorder result belongs to (the side that was active when it was opened).
    var target by remember { mutableStateOf(Side.FRONT) }

    val imagePicker = rememberLauncherForActivityResult(
        ActivityResultContracts.PickMultipleVisualMedia()
    ) { uris: List<Uri> -> viewModel.addImages(target, uris) }

    val audioPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri: Uri? -> if (uri != null) viewModel.addAttachment(target, uri, AttachmentKind.AUDIO) }

    val filePicker = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri: Uri? -> if (uri != null) viewModel.addAttachment(target, uri, AttachmentKind.FILE) }

    val activeSide = viewModel.activeSide()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .systemBarsPadding()
            .imePadding()
            .padding(horizontal = 16.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
            }
            Text(
                if (viewModel.isEditing) "Edit Card" else "Add Card",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.weight(1f)
            )
            Box {
                AssistChip(
                    onClick = { menu = true },
                    label = { Text(selectedDeck?.name ?: "Choose deck", maxLines = 1) },
                    trailingIcon = { Icon(Icons.Filled.KeyboardArrowDown, contentDescription = null) }
                )
                DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                    decks.forEach { d ->
                        DropdownMenuItem(
                            text = { Text(d.deck.name) },
                            onClick = {
                                viewModel.deckId = d.deck.id
                                menu = false
                            }
                        )
                    }
                }
            }
        }

        // The single, shared toolbar. It always works on the active side (Front or Back).
        FormattingToolbar(
            side = activeSide,
            onInsertImage = {
                target = viewModel.active
                imagePicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
            },
            onInsertAudio = {
                target = viewModel.active
                audioPicker.launch(arrayOf("audio/*"))
            },
            onRecordAudio = {
                target = viewModel.active
                showRecorder = true
            },
            onAttachFile = {
                target = viewModel.active
                filePicker.launch(arrayOf("*/*"))
            },
            modifier = Modifier.padding(top = 4.dp)
        )
        Text(
            "Formatting applies to the highlighted card side (${if (viewModel.active == Side.FRONT) "Front" else "Back"}).",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(start = 6.dp, top = 4.dp, bottom = 8.dp)
        )

        if (!viewModel.loaded) {
            Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
                Text("Loading\u2026", color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        } else {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                SideEditor(
                    title = "Front",
                    placeholder = "Enter your question\u2026",
                    side = viewModel.front,
                    active = viewModel.active == Side.FRONT,
                    media = media,
                    onActivate = { viewModel.active = Side.FRONT },
                    onRemoveImage = { viewModel.removeImage(Side.FRONT, it) },
                    onRemoveAttachment = { viewModel.removeAttachment(Side.FRONT, it) }
                )
                SideEditor(
                    title = "Back",
                    placeholder = "Enter the answer\u2026",
                    side = viewModel.back,
                    active = viewModel.active == Side.BACK,
                    media = media,
                    onActivate = { viewModel.active = Side.BACK },
                    onRemoveImage = { viewModel.removeImage(Side.BACK, it) },
                    onRemoveAttachment = { viewModel.removeAttachment(Side.BACK, it) }
                )
                Spacer(Modifier.height(8.dp))
            }
        }

        Spacer(Modifier.height(8.dp))
        PrimaryButton(
            text = if (viewModel.isEditing) "Save Changes" else "Save Card",
            enabled = viewModel.loaded,
            onClick = {
                viewModel.save(
                    onSaved = {
                        if (viewModel.isEditing) {
                            onBack()
                        } else {
                            Toast.makeText(context, "Card saved", Toast.LENGTH_SHORT).show()
                        }
                    },
                    onInvalid = { Toast.makeText(context, it, Toast.LENGTH_SHORT).show() }
                )
            }
        )
        Spacer(Modifier.height(12.dp))
    }

    if (showRecorder) {
        AudioRecorderDialog(
            media = media,
            onSaved = { file ->
                viewModel.addRecording(target, file)
                showRecorder = false
            },
            onDismiss = { showRecorder = false }
        )
    }
}
