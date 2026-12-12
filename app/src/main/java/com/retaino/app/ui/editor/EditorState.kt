package com.retaino.app.ui.editor

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue
import com.retaino.app.data.Attachment
import com.retaino.app.data.Block
import com.retaino.app.data.ImageBlock
import com.retaino.app.data.ListType
import com.retaino.app.data.ParagraphBlock
import com.retaino.app.data.SideContent
import com.retaino.app.data.SpanType
import com.retaino.app.data.Spans
import com.retaino.app.data.StyleFlags
import com.retaino.app.data.Span

enum class Side { FRONT, BACK }

object Ids {
    private var n = 0L
    fun next(): Long = ++n
}

sealed class BlockState {
    abstract val id: Long
}

/** One paragraph (or list item). Holds its own text, selection, style ranges and typing style. */
class ParagraphState(
    override val id: Long,
    text: String = "",
    initialSpans: List<Span> = emptyList(),
    initialList: ListType = ListType.NONE
) : BlockState() {
    var value by mutableStateOf(TextFieldValue(text))
    var spans by mutableStateOf(initialSpans)
    var list by mutableStateOf(initialList)

    /** Explicit style for the next typed characters (set by the toolbar); null = follow the text. */
    var typing by mutableStateOf<StyleFlags?>(null)
}

class ImageState(override val id: Long, val file: String) : BlockState()

/**
 * Everything one side of the card (Front or Back) needs: its own paragraphs, images,
 * attachments, focus and formatting state. Front and Back never share any of it.
 */
class SideState {
    val blocks = mutableStateListOf<BlockState>()
    val attachments = mutableStateListOf<Attachment>()
    var focusedId by mutableLongStateOf(-1L)
    var pendingFocusId by mutableLongStateOf(-1L)

    init {
        reset()
    }

    fun reset() {
        blocks.clear()
        attachments.clear()
        focusedId = -1L
        blocks.add(ParagraphState(Ids.next()))
    }

    fun load(c: SideContent) {
        blocks.clear()
        attachments.clear()
        focusedId = -1L
        for (b in c.blocks) {
            when (b) {
                is ParagraphBlock -> blocks.add(ParagraphState(Ids.next(), b.text, b.spans, b.list))
                is ImageBlock -> blocks.add(ImageState(Ids.next(), b.file))
            }
        }
        attachments.addAll(c.attachments)
        ensureTrailingParagraph()
    }

    fun toContent(): SideContent {
        val out = mutableListOf<Block>()
        for (b in blocks) {
            when (b) {
                is ParagraphState -> out.add(
                    ParagraphBlock(b.value.text, Spans.normalize(b.spans, b.value.text.length), b.list)
                )
                is ImageState -> out.add(ImageBlock(b.file))
            }
        }
        while (out.size > 1) {
            val last = out.last()
            if (last is ParagraphBlock && last.text.isEmpty() && last.list == ListType.NONE) {
                out.removeAt(out.lastIndex)
            } else break
        }
        if (out.isEmpty()) out.add(ParagraphBlock(""))
        return SideContent(out, attachments.toList())
    }

    private fun ensureTrailingParagraph() {
        if (blocks.isEmpty() || blocks.last() !is ParagraphState) blocks.add(ParagraphState(Ids.next()))
    }

    fun focusedParagraph(): ParagraphState? =
        (blocks.firstOrNull { it.id == focusedId } as? ParagraphState)
            ?: (blocks.lastOrNull { it is ParagraphState } as? ParagraphState)

    // ------------------------------------------------------------------ typing & formatting

    /** Called for every change made by the keyboard in a paragraph. Keeps styles attached to text. */
    fun onChange(p: ParagraphState, new: TextFieldValue) {
        val old = p.value
        if (new.text == old.text) {
            // Only the cursor / selection moved: typing style goes back to "follow the text".
            if (new.selection != old.selection) p.typing = null
            p.value = new
            return
        }
        val oldText = old.text
        val newText = new.text
        var start = 0
        var oldEnd = 0
        var newEnd = 0
        var resolved = false

        val d = newText.length - oldText.length
        if (d > 0 && new.selection.collapsed) {
            val s = new.selection.start - d
            if (s >= 0 && s <= oldText.length &&
                newText.startsWith(oldText.substring(0, s)) &&
                newText.endsWith(oldText.substring(s))
            ) {
                start = s
                oldEnd = s
                newEnd = s + d
                resolved = true
            }
        }
        if (!resolved) {
            val maxPrefix = minOf(oldText.length, newText.length)
            var prefix = 0
            while (prefix < maxPrefix && oldText[prefix] == newText[prefix]) prefix++
            var suffix = 0
            val maxSuffix = maxPrefix - prefix
            while (suffix < maxSuffix &&
                oldText[oldText.length - 1 - suffix] == newText[newText.length - 1 - suffix]
            ) suffix++
            start = prefix
            oldEnd = oldText.length - suffix
            newEnd = newText.length - suffix
        }

        val style = p.typing ?: Spans.styleAt(p.spans, oldText.length, start)
        var spans = Spans.remap(p.spans, start, oldEnd, newEnd)
        if (newEnd > start) {
            spans = Spans.clear(spans, null, start, newEnd)
            spans = Spans.addStyle(spans, start, newEnd, style)
        }
        p.spans = Spans.normalize(spans, newText.length)
        p.value = new
        if (newText.contains('\n')) splitParagraph(p)
    }

    /** Enter key (or pasted line breaks): every line becomes its own paragraph. */
    private fun splitParagraph(p: ParagraphState) {
        val text = p.value.text
        if (text == "\n" && p.list != ListType.NONE) {
            // Enter on an empty list item ends the list.
            p.value = TextFieldValue("", TextRange(0))
            p.spans = emptyList()
            p.list = ListType.NONE
            return
        }
        val cursor = p.value.selection.end.coerceIn(0, text.length)
        val starts = mutableListOf(0)
        text.forEachIndexed { i, c -> if (c == '\n') starts.add(i + 1) }
        val base = p.spans
        val firstEnd = starts[1] - 1
        val carry = p.typing ?: Spans.styleAt(base, text.length, firstEnd)

        var cursorPart = 0
        for (i in starts.indices) if (starts[i] <= cursor) cursorPart = i

        val created = mutableListOf<ParagraphState>()
        for (i in starts.indices) {
            val from = starts[i]
            val to = if (i + 1 < starts.size) starts[i + 1] - 1 else text.length
            val partText = text.substring(from, to)
            val st = if (i == 0) p else ParagraphState(Ids.next(), initialList = p.list)
            st.spans = Spans.slice(base, from, to)
            val sel = if (i == cursorPart) (cursor - from).coerceIn(0, partText.length) else partText.length
            st.value = TextFieldValue(partText, TextRange(sel))
            st.typing = if (i > 0 && partText.isEmpty()) carry else null
            if (i > 0) created.add(st)
        }
        val index = blocks.indexOf(p)
        blocks.addAll(index + 1, created)
        val target = if (cursorPart == 0) p else created[cursorPart - 1]
        pendingFocusId = target.id
    }

    /** Backspace at the very start of a paragraph. Returns true when it was handled. */
    fun backspaceAtStart(p: ParagraphState): Boolean {
        if (p.list != ListType.NONE) {
            p.list = ListType.NONE
            return true
        }
        val i = blocks.indexOf(p)
        if (i <= 0) return false
        val prev = blocks[i - 1] as? ParagraphState ?: return false
        val junction = prev.value.text.length
        val merged = prev.value.text + p.value.text
        prev.spans = Spans.normalize(prev.spans + Spans.shift(p.spans, junction), merged.length)
        prev.value = TextFieldValue(merged, TextRange(junction))
        prev.typing = null
        blocks.removeAt(i)
        pendingFocusId = prev.id
        return true
    }

    // ------------------------------------------------------------------ toolbar actions

    fun toggleStyle(type: SpanType) {
        val p = focusedParagraph() ?: return
        val sel = p.value.selection
        if (!sel.collapsed) {
            p.spans = Spans.toggle(p.spans, type, sel.min, sel.max)
        } else {
            val current = p.typing ?: Spans.styleAt(p.spans, p.value.text.length, sel.start)
            p.typing = current.toggled(type)
        }
    }

    fun applyColor(color: Int?) {
        val p = focusedParagraph() ?: return
        val sel = p.value.selection
        if (!sel.collapsed) {
            p.spans = Spans.setColor(p.spans, sel.min, sel.max, color)
        } else {
            val current = p.typing ?: Spans.styleAt(p.spans, p.value.text.length, sel.start)
            p.typing = current.copy(color = color)
        }
        pendingFocusId = p.id
    }

    fun toggleList(kind: ListType) {
        val p = focusedParagraph() ?: return
        p.list = if (p.list == kind) ListType.NONE else kind
    }

    fun styleOfFocus(): StyleFlags {
        val p = focusedParagraph() ?: return StyleFlags()
        val sel = p.value.selection
        return if (!sel.collapsed) {
            StyleFlags(
                bold = Spans.covers(p.spans, SpanType.BOLD, sel.min, sel.max),
                italic = Spans.covers(p.spans, SpanType.ITALIC, sel.min, sel.max),
                underline = Spans.covers(p.spans, SpanType.UNDERLINE, sel.min, sel.max),
                color = p.spans.firstOrNull {
                    it.type == SpanType.COLOR && it.start <= sel.min && it.end >= sel.max
                }?.color
            )
        } else {
            p.typing ?: Spans.styleAt(p.spans, p.value.text.length, sel.start)
        }
    }

    fun listOfFocus(): ListType = focusedParagraph()?.list ?: ListType.NONE

    // ------------------------------------------------------------------ images & attachments

    /** Inserts the images at the cursor of the focused paragraph, keeping their position in the text. */
    fun insertImages(files: List<String>) {
        if (files.isEmpty()) return
        val p = focusedParagraph() ?: ParagraphState(Ids.next()).also { blocks.add(it) }
        val text = p.value.text
        val wasFocused = blocks.any { it.id == focusedId }
        val cursor = if (wasFocused) p.value.selection.end.coerceIn(0, text.length) else text.length

        val leftText = text.substring(0, cursor)
        val rightText = text.substring(cursor)
        val leftSpans = Spans.slice(p.spans, 0, cursor)
        val rightSpans = Spans.slice(p.spans, cursor, text.length)
        val right = ParagraphState(
            Ids.next(), rightText, rightSpans,
            if (rightText.isNotEmpty()) p.list else ListType.NONE
        )
        p.spans = leftSpans
        p.value = TextFieldValue(leftText, TextRange(leftText.length))
        p.typing = null

        val toAdd = mutableListOf<BlockState>()
        files.forEach { toAdd.add(ImageState(Ids.next(), it)) }
        toAdd.add(right)
        blocks.addAll(blocks.indexOf(p) + 1, toAdd)
        pendingFocusId = right.id
    }

    fun removeImage(id: Long): String? {
        val img = blocks.firstOrNull { it.id == id } as? ImageState ?: return null
        blocks.remove(img)
        ensureTrailingParagraph()
        return img.file
    }
}
