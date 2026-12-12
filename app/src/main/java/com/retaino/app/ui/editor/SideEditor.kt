package com.retaino.app.ui.editor

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.key
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.retaino.app.data.Attachment
import com.retaino.app.data.ListType
import com.retaino.app.data.MediaStorage
import com.retaino.app.ui.components.AttachmentList
import com.retaino.app.ui.components.GridImage
import com.retaino.app.ui.components.ImageGrid
import com.retaino.app.ui.components.ImagePreviewDialog
import com.retaino.app.ui.components.SpanTransformation

private class ImageGroupState(val images: List<ImageState>)

/**
 * One editing area (Front or Back). The border turns blue while this side is the active one.
 */
@Composable
fun SideEditor(
    title: String,
    placeholder: String,
    side: SideState,
    active: Boolean,
    media: MediaStorage,
    onActivate: () -> Unit,
    onRemoveImage: (Long) -> Unit,
    onRemoveAttachment: (Attachment) -> Unit
) {
    val scheme = MaterialTheme.colorScheme
    var preview by remember { mutableStateOf<String?>(null) }

    // Group consecutive images so they are shown in a tidy grid, and work out list numbers.
    val items = mutableListOf<Any>()
    val numbers = HashMap<Long, Int>()
    var run = mutableListOf<ImageState>()
    var counter = 0
    for (b in side.blocks) {
        when (b) {
            is ImageState -> {
                counter = 0
                run.add(b)
            }
            is ParagraphState -> {
                if (run.isNotEmpty()) {
                    items.add(ImageGroupState(run))
                    run = mutableListOf()
                }
                counter = if (b.list == ListType.NUMBERED) counter + 1 else 0
                if (b.list == ListType.NUMBERED) numbers[b.id] = counter
                items.add(b)
            }
        }
    }
    if (run.isNotEmpty()) items.add(ImageGroupState(run))

    val onlyEmptyParagraph = side.blocks.size == 1 &&
        (side.blocks.first() as? ParagraphState)?.value?.text.isNullOrEmpty()

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = scheme.surface),
        border = BorderStroke(if (active) 2.dp else 1.dp, if (active) scheme.primary else scheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null
                ) {
                    onActivate()
                    side.focusedParagraph()?.let { side.pendingFocusId = it.id }
                }
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color = scheme.primary
            )
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 72.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                for (item in items) {
                    when (item) {
                        is ParagraphState -> key(item.id) {
                            ParagraphEditor(
                                side = side,
                                p = item,
                                numberLabel = numbers[item.id]?.let { "$it." },
                                placeholder = if (onlyEmptyParagraph) placeholder else null,
                                onFocused = onActivate
                            )
                        }
                        is ImageGroupState -> key(item.images.first().id) {
                            ImageGrid(
                                images = item.images.map { GridImage(it.id, it.file) },
                                media = media,
                                onPreview = { preview = it },
                                onRemove = onRemoveImage,
                                modifier = Modifier.padding(vertical = 4.dp)
                            )
                        }
                    }
                }
            }
            AttachmentList(side.attachments, media, onRemove = onRemoveAttachment)
        }
    }

    val p = preview
    if (p != null) ImagePreviewDialog(media.fileOf(p), onDismiss = { preview = null })
}

@Composable
private fun ParagraphEditor(
    side: SideState,
    p: ParagraphState,
    numberLabel: String?,
    placeholder: String?,
    onFocused: () -> Unit
) {
    val scheme = MaterialTheme.colorScheme
    val focusRequester = remember { FocusRequester() }
    val transformation = remember(p.spans) { SpanTransformation(p.spans) }
    val textStyle = TextStyle(color = scheme.onSurface, fontSize = 17.sp, lineHeight = 24.sp)

    LaunchedEffect(side.pendingFocusId) {
        if (side.pendingFocusId == p.id) {
            try {
                focusRequester.requestFocus()
            } catch (_: Exception) {
            }
            side.pendingFocusId = -1L
        }
    }

    Row(verticalAlignment = Alignment.Top) {
        if (p.list != ListType.NONE) {
            Text(
                if (p.list == ListType.BULLET) "\u2022" else (numberLabel ?: "1."),
                style = textStyle,
                modifier = Modifier.width(28.dp)
            )
        }
        BasicTextField(
            value = p.value,
            onValueChange = { side.onChange(p, it) },
            modifier = Modifier
                .weight(1f)
                .focusRequester(focusRequester)
                .onFocusChanged {
                    if (it.isFocused) {
                        side.focusedId = p.id
                        onFocused()
                    }
                }
                .onPreviewKeyEvent { e ->
                    if (e.type == KeyEventType.KeyDown && e.key == Key.Backspace &&
                        p.value.selection.collapsed && p.value.selection.start == 0
                    ) side.backspaceAtStart(p) else false
                },
            textStyle = textStyle,
            cursorBrush = SolidColor(scheme.primary),
            visualTransformation = transformation,
            decorationBox = { inner ->
                Box {
                    if (placeholder != null && p.value.text.isEmpty()) {
                        Text(placeholder, style = textStyle.copy(color = scheme.onSurfaceVariant))
                    }
                    inner()
                }
            }
        )
    }
}
