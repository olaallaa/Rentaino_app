package com.retaino.app.ui.components

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.media.MediaPlayer
import android.webkit.MimeTypeMap
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImage
import com.retaino.app.RetainoApp
import com.retaino.app.data.Attachment
import com.retaino.app.data.AttachmentKind
import com.retaino.app.data.ImageBlock
import com.retaino.app.data.ListType
import com.retaino.app.data.MediaStorage
import com.retaino.app.data.ParagraphBlock
import com.retaino.app.data.SideContent
import com.retaino.app.data.Span
import com.retaino.app.data.SpanType
import java.io.File

@Composable
fun rememberMedia(): MediaStorage {
    val ctx = LocalContext.current
    return remember { (ctx.applicationContext as RetainoApp).container.media }
}

/** Turns plain text + style ranges into a styled string. Used by the editor and the study screen. */
fun buildStyled(text: String, spans: List<Span>): AnnotatedString = buildAnnotatedString {
    append(text)
    for (s in spans) {
        val st = s.start.coerceIn(0, text.length)
        val en = s.end.coerceIn(0, text.length)
        if (en <= st) continue
        val style = when (s.type) {
            SpanType.BOLD -> SpanStyle(fontWeight = FontWeight.Bold)
            SpanType.ITALIC -> SpanStyle(fontStyle = FontStyle.Italic)
            SpanType.UNDERLINE -> SpanStyle(textDecoration = TextDecoration.Underline)
            SpanType.COLOR -> SpanStyle(color = Color(s.color))
        }
        addStyle(style, st, en)
    }
}

/** Displays styles while editing; the text itself stays plain (offsets are unchanged). */
class SpanTransformation(private val spans: List<Span>) : VisualTransformation {
    override fun filter(text: AnnotatedString): TransformedText =
        TransformedText(buildStyled(text.text, spans), OffsetMapping.Identity)
}

data class GridImage(val id: Long, val file: String)

@Composable
fun ImageGrid(
    images: List<GridImage>,
    media: MediaStorage,
    onPreview: (String) -> Unit,
    modifier: Modifier = Modifier,
    onRemove: ((Long) -> Unit)? = null
) {
    val single = images.size == 1
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        images.chunked(2).forEach { row ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                row.forEach { img ->
                    key(img.id) {
                        ImageTile(img, media, single, onPreview, onRemove, Modifier.weight(1f))
                    }
                }
                if (row.size == 1 && !single) Spacer(Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun ImageTile(
    img: GridImage,
    media: MediaStorage,
    single: Boolean,
    onPreview: (String) -> Unit,
    onRemove: ((Long) -> Unit)?,
    modifier: Modifier
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant)
            .clickable { onPreview(img.file) }
    ) {
        AsyncImage(
            model = media.fileOf(img.file),
            contentDescription = "Image. Tap to enlarge",
            contentScale = if (single) ContentScale.Fit else ContentScale.Crop,
            modifier = if (single) {
                Modifier
                    .fillMaxWidth()
                    .heightIn(max = 260.dp)
            } else {
                Modifier
                    .fillMaxWidth()
                    .height(150.dp)
            }
        )
        if (onRemove != null) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(6.dp)
                    .size(28.dp)
                    .clip(CircleShape)
                    .background(Color.Black.copy(alpha = 0.55f))
                    .clickable { onRemove(img.id) },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    Icons.Filled.Close,
                    contentDescription = "Remove image",
                    tint = Color.White,
                    modifier = Modifier.size(16.dp)
                )
            }
        }
    }
}

/** Full-screen image viewer with pinch-to-zoom. */
@Composable
fun ImagePreviewDialog(file: File, onDismiss: () -> Unit) {
    var scale by remember { mutableFloatStateOf(1f) }
    var offset by remember { mutableStateOf(Offset.Zero) }
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.92f))
        ) {
            AsyncImage(
                model = file,
                contentDescription = "Large preview",
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .fillMaxSize()
                    .pointerInput(Unit) {
                        detectTransformGestures { _, pan, zoom, _ ->
                            scale = (scale * zoom).coerceIn(1f, 5f)
                            offset = if (scale <= 1f) Offset.Zero else offset + pan
                        }
                    }
                    .graphicsLayer(
                        scaleX = scale,
                        scaleY = scale,
                        translationX = offset.x,
                        translationY = offset.y
                    )
            )
            IconButton(
                onClick = onDismiss,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .statusBarsPadding()
                    .padding(8.dp)
            ) {
                Icon(Icons.Filled.Close, contentDescription = "Close preview", tint = Color.White)
            }
        }
    }
}

// ---------------------------------------------------------------------------------- attachments

class AudioPlayerController(private val file: File) {
    private var player: MediaPlayer? = null
    var playing by mutableStateOf(false)

    fun toggle() {
        if (playing) pause() else play()
    }

    private fun play() {
        try {
            val mp = player ?: MediaPlayer().apply {
                setDataSource(file.absolutePath)
                prepare()
                setOnCompletionListener {
                    playing = false
                    it.seekTo(0)
                }
            }.also { player = it }
            mp.start()
            playing = true
        } catch (e: Exception) {
            release()
        }
    }

    fun pause() {
        player?.let { if (it.isPlaying) it.pause() }
        playing = false
    }

    fun release() {
        player?.release()
        player = null
        playing = false
    }
}

fun openAttachment(context: Context, media: MediaStorage, att: Attachment) {
    val file = media.fileOf(att.file)
    val ext = MimeTypeMap.getFileExtensionFromUrl(att.name).lowercase()
    val mime = att.mime.ifBlank {
        MimeTypeMap.getSingleton().getMimeTypeFromExtension(ext) ?: "*/*"
    }
    val intent = Intent(Intent.ACTION_VIEW)
        .setDataAndType(media.shareUri(file), mime)
        .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    try {
        context.startActivity(intent)
    } catch (e: ActivityNotFoundException) {
        Toast.makeText(context, "No app found to open this file.", Toast.LENGTH_SHORT).show()
    }
}

@Composable
fun AttachmentList(
    attachments: List<Attachment>,
    media: MediaStorage,
    modifier: Modifier = Modifier,
    onRemove: ((Attachment) -> Unit)? = null
) {
    if (attachments.isEmpty()) return
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        attachments.forEach { att ->
            key(att.file) { AttachmentRow(att, media, onRemove) }
        }
    }
}

@Composable
private fun AttachmentRow(att: Attachment, media: MediaStorage, onRemove: ((Attachment) -> Unit)?) {
    val context = LocalContext.current
    val scheme = MaterialTheme.colorScheme
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = scheme.primaryContainer.copy(alpha = 0.55f),
        border = BorderStroke(1.dp, scheme.outlineVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        if (att.kind == AttachmentKind.AUDIO) {
            val controller = remember(att.file) { AudioPlayerController(media.fileOf(att.file)) }
            DisposableEffect(controller) { onDispose { controller.release() } }
            Row(
                modifier = Modifier.padding(start = 4.dp, end = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = { controller.toggle() }) {
                    Icon(
                        if (controller.playing) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                        contentDescription = if (controller.playing) "Pause audio" else "Play audio",
                        tint = scheme.primary
                    )
                }
                Text(
                    att.name,
                    modifier = Modifier.weight(1f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    color = scheme.onSurface
                )
                RemoveButton(att, onRemove)
            }
        } else {
            Row(
                modifier = Modifier
                    .clickable { openAttachment(context, media, att) }
                    .padding(start = 14.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Filled.Description, contentDescription = null, tint = scheme.primary)
                Spacer(Modifier.width(12.dp))
                Text(
                    att.name,
                    modifier = Modifier
                        .weight(1f)
                        .padding(vertical = 12.dp),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    color = scheme.onSurface
                )
                RemoveButton(att, onRemove)
            }
        }
    }
}

@Composable
private fun RemoveButton(att: Attachment, onRemove: ((Attachment) -> Unit)?) {
    if (onRemove != null) {
        IconButton(onClick = { onRemove(att) }) {
            Icon(
                Icons.Filled.Close,
                contentDescription = "Remove attachment",
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

// ---------------------------------------------------------------------------------- read-only view

private class ImageRun(val images: List<ImageBlock>)

/** Shows one side of a card (study screen): formatted text, images in place, audio and files. */
@Composable
fun RichContentView(
    content: SideContent,
    modifier: Modifier = Modifier,
    centerText: Boolean = true,
    fontSize: TextUnit = 20.sp
) {
    val media = rememberMedia()
    var preview by remember { mutableStateOf<String?>(null) }
    val color = MaterialTheme.colorScheme.onSurface

    val items = remember(content) {
        val out = mutableListOf<Any>()
        var run = mutableListOf<ImageBlock>()
        for (b in content.blocks) {
            if (b is ImageBlock) {
                run.add(b)
            } else {
                if (run.isNotEmpty()) {
                    out.add(ImageRun(run))
                    run = mutableListOf()
                }
                out.add(b)
            }
        }
        if (run.isNotEmpty()) out.add(ImageRun(run))
        out
    }

    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        var number = 0
        for (item in items) {
            when (item) {
                is ParagraphBlock -> {
                    number = if (item.list == ListType.NUMBERED) number + 1 else 0
                    if (item.text.isEmpty() && item.list == ListType.NONE) continue
                    Row(Modifier.fillMaxWidth()) {
                        if (item.list != ListType.NONE) {
                            Text(
                                if (item.list == ListType.BULLET) "\u2022" else "$number.",
                                modifier = Modifier.width(28.dp),
                                color = color,
                                fontSize = fontSize,
                                lineHeight = fontSize * 1.4f
                            )
                        }
                        Text(
                            buildStyled(item.text, item.spans),
                            modifier = Modifier.weight(1f),
                            color = color,
                            fontSize = fontSize,
                            lineHeight = fontSize * 1.4f,
                            textAlign = if (centerText && item.list == ListType.NONE) TextAlign.Center else TextAlign.Start
                        )
                    }
                }
                is ImageRun -> {
                    number = 0
                    ImageGrid(
                        images = item.images.mapIndexed { i, b -> GridImage(i.toLong(), b.file) },
                        media = media,
                        onPreview = { preview = it }
                    )
                }
            }
        }
        AttachmentList(content.attachments, media)
    }

    val p = preview
    if (p != null) ImagePreviewDialog(media.fileOf(p), onDismiss = { preview = null })
}
