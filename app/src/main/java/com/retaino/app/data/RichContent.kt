package com.retaino.app.data

import org.json.JSONArray
import org.json.JSONObject
import kotlin.math.max

/* ----------------------------------------------------------------------------------------------
 * Structured rich-text model used by the card editor, the database and the study screen.
 * A card side is a list of blocks (paragraphs and images) plus attachments. Paragraphs carry
 * plain text + style ranges (spans) – no HTML or Markdown is ever stored in the text.
 * -------------------------------------------------------------------------------------------- */

enum class SpanType(val key: String) {
    BOLD("b"), ITALIC("i"), UNDERLINE("u"), COLOR("c");

    companion object {
        fun fromKey(k: String): SpanType? = entries.firstOrNull { it.key == k }
    }
}

data class Span(val type: SpanType, val start: Int, val end: Int, val color: Int = 0)

enum class ListType { NONE, BULLET, NUMBERED }

sealed interface Block
data class ParagraphBlock(
    val text: String,
    val spans: List<Span> = emptyList(),
    val list: ListType = ListType.NONE
) : Block

/** [file] is the name of a file inside the app-managed media folder. */
data class ImageBlock(val file: String) : Block

enum class AttachmentKind { AUDIO, FILE }

data class Attachment(val kind: AttachmentKind, val file: String, val name: String, val mime: String)

data class SideContent(val blocks: List<Block>, val attachments: List<Attachment> = emptyList()) {
    val isEmpty: Boolean
        get() = attachments.isEmpty() &&
            blocks.none { (it is ParagraphBlock && it.text.isNotBlank()) || it is ImageBlock }

    fun plainText(): String =
        blocks.filterIsInstance<ParagraphBlock>().joinToString("\n") { it.text }.trim()

    companion object {
        val EMPTY = SideContent(listOf(ParagraphBlock("")))
    }
}

/** Bold / italic / underline / colour that apply to one position or to newly typed text. */
data class StyleFlags(
    val bold: Boolean = false,
    val italic: Boolean = false,
    val underline: Boolean = false,
    val color: Int? = null
) {
    fun has(type: SpanType): Boolean = when (type) {
        SpanType.BOLD -> bold
        SpanType.ITALIC -> italic
        SpanType.UNDERLINE -> underline
        SpanType.COLOR -> color != null
    }

    fun toggled(type: SpanType): StyleFlags = when (type) {
        SpanType.BOLD -> copy(bold = !bold)
        SpanType.ITALIC -> copy(italic = !italic)
        SpanType.UNDERLINE -> copy(underline = !underline)
        SpanType.COLOR -> this
    }
}

/** Pure functions that keep style ranges correct while text is edited. */
object Spans {

    fun normalize(spans: List<Span>, length: Int = Int.MAX_VALUE): List<Span> {
        val cleaned = spans
            .map { it.copy(start = it.start.coerceIn(0, length), end = it.end.coerceIn(0, length)) }
            .filter { it.end > it.start }
        val result = mutableListOf<Span>()
        cleaned.groupBy { it.type to (if (it.type == SpanType.COLOR) it.color else 0) }
            .forEach { (_, group) ->
                val sorted = group.sortedBy { it.start }
                var cur = sorted.first()
                for (s in sorted.drop(1)) {
                    if (s.start <= cur.end) {
                        cur = cur.copy(end = max(cur.end, s.end))
                    } else {
                        result += cur
                        cur = s
                    }
                }
                result += cur
            }
        return result.sortedWith(compareBy({ it.start }, { it.type.ordinal }))
    }

    /** Removes [type] (or every type when null) from the range [s, e). */
    fun clear(spans: List<Span>, type: SpanType?, s: Int, e: Int): List<Span> {
        val out = mutableListOf<Span>()
        for (sp in spans) {
            if ((type != null && sp.type != type) || sp.end <= s || sp.start >= e) {
                out += sp
                continue
            }
            if (sp.start < s) out += sp.copy(end = s)
            if (sp.end > e) out += sp.copy(start = e)
        }
        return out
    }

    fun add(spans: List<Span>, type: SpanType, s: Int, e: Int, color: Int = 0): List<Span> =
        if (e <= s) spans else normalize(spans + Span(type, s, e, color))

    fun addStyle(spans: List<Span>, s: Int, e: Int, flags: StyleFlags): List<Span> {
        var r = spans
        if (flags.bold) r = add(r, SpanType.BOLD, s, e)
        if (flags.italic) r = add(r, SpanType.ITALIC, s, e)
        if (flags.underline) r = add(r, SpanType.UNDERLINE, s, e)
        val c = flags.color
        if (c != null) r = add(r, SpanType.COLOR, s, e, c)
        return r
    }

    fun covers(spans: List<Span>, type: SpanType, s: Int, e: Int): Boolean =
        spans.any { it.type == type && it.start <= s && it.end >= e }

    fun toggle(spans: List<Span>, type: SpanType, s: Int, e: Int): List<Span> =
        if (covers(spans, type, s, e)) normalize(clear(spans, type, s, e)) else add(spans, type, s, e)

    fun setColor(spans: List<Span>, s: Int, e: Int, color: Int?): List<Span> {
        val cleared = clear(spans, SpanType.COLOR, s, e)
        return if (color == null) normalize(cleared) else add(cleared, SpanType.COLOR, s, e, color)
    }

    /** Style of the character just before [pos] (or the first character when pos is 0). */
    fun styleAt(spans: List<Span>, textLength: Int, pos: Int): StyleFlags {
        if (textLength == 0) return StyleFlags()
        val idx = if (pos > 0) pos - 1 else 0
        val hit = spans.filter { it.start <= idx && it.end > idx }
        return StyleFlags(
            bold = hit.any { it.type == SpanType.BOLD },
            italic = hit.any { it.type == SpanType.ITALIC },
            underline = hit.any { it.type == SpanType.UNDERLINE },
            color = hit.firstOrNull { it.type == SpanType.COLOR }?.color
        )
    }

    /** Text [p, oldEnd) was replaced by text [p, newEnd). Moves the ranges accordingly. */
    fun remap(spans: List<Span>, p: Int, oldEnd: Int, newEnd: Int): List<Span> {
        val delta = newEnd - oldEnd
        fun mapStart(x: Int) = when {
            x < p -> x
            x >= oldEnd -> x + delta
            else -> p
        }
        fun mapEnd(x: Int) = when {
            x <= p -> x
            x >= oldEnd -> x + delta
            else -> p
        }
        return spans.map { it.copy(start = mapStart(it.start), end = mapEnd(it.end)) }
            .filter { it.end > it.start }
    }

    /** Ranges inside [from, to), shifted so that [from] becomes 0. */
    fun slice(spans: List<Span>, from: Int, to: Int): List<Span> =
        spans.mapNotNull {
            val s = max(it.start, from) - from
            val e = minOf(it.end, to) - from
            if (e > s) it.copy(start = s, end = e) else null
        }

    fun shift(spans: List<Span>, by: Int): List<Span> =
        spans.map { it.copy(start = it.start + by, end = it.end + by) }
}

/** Reads text saved by older builds (which used <b>, <i>, <u> tags) into the new structure. */
object LegacyText {
    private val tags = listOf("<b>", "</b>", "<i>", "</i>", "<u>", "</u>")
    private val numbered = Regex("^\\d+\\. ")

    fun toBlocks(raw: String): List<Block> {
        val sb = StringBuilder()
        val spans = mutableListOf<Span>()
        var bold = -1
        var ital = -1
        var und = -1
        var i = 0
        while (i < raw.length) {
            val tag = tags.firstOrNull { raw.startsWith(it, i) }
            if (tag == null) {
                sb.append(raw[i])
                i++
                continue
            }
            when (tag) {
                "<b>" -> bold = sb.length
                "<i>" -> ital = sb.length
                "<u>" -> und = sb.length
                "</b>" -> {
                    if (bold >= 0) spans += Span(SpanType.BOLD, bold, sb.length)
                    bold = -1
                }
                "</i>" -> {
                    if (ital >= 0) spans += Span(SpanType.ITALIC, ital, sb.length)
                    ital = -1
                }
                "</u>" -> {
                    if (und >= 0) spans += Span(SpanType.UNDERLINE, und, sb.length)
                    und = -1
                }
            }
            i += tag.length
        }
        val text = sb.toString()
        val all = Spans.normalize(spans, text.length)
        val blocks = mutableListOf<Block>()
        var from = 0
        while (true) {
            val nl = text.indexOf('\n', from)
            val to = if (nl < 0) text.length else nl
            val line = text.substring(from, to)
            var lineFrom = from
            var list = ListType.NONE
            if (line.startsWith("\u2022 ")) {
                list = ListType.BULLET
                lineFrom += 2
            } else {
                val m = numbered.find(line)
                if (m != null) {
                    list = ListType.NUMBERED
                    lineFrom += m.value.length
                }
            }
            blocks += ParagraphBlock(text.substring(lineFrom, to), Spans.slice(all, lineFrom, to), list)
            if (nl < 0) break
            from = nl + 1
        }
        return blocks
    }
}

object RichCodec {
    private const val VERSION = 1

    fun encode(c: SideContent): String {
        val root = JSONObject()
        root.put("v", VERSION)
        val blocks = JSONArray()
        for (b in c.blocks) {
            val o = JSONObject()
            when (b) {
                is ParagraphBlock -> {
                    o.put("t", "p")
                    o.put("text", b.text)
                    if (b.list != ListType.NONE) o.put("list", b.list.name)
                    if (b.spans.isNotEmpty()) {
                        val sa = JSONArray()
                        for (s in b.spans) {
                            val so = JSONObject()
                            so.put("k", s.type.key)
                            so.put("s", s.start)
                            so.put("e", s.end)
                            if (s.type == SpanType.COLOR) so.put("c", s.color)
                            sa.put(so)
                        }
                        o.put("spans", sa)
                    }
                }
                is ImageBlock -> {
                    o.put("t", "img")
                    o.put("file", b.file)
                }
            }
            blocks.put(o)
        }
        root.put("blocks", blocks)
        val att = JSONArray()
        for (a in c.attachments) {
            val o = JSONObject()
            o.put("k", a.kind.name)
            o.put("file", a.file)
            o.put("name", a.name)
            o.put("mime", a.mime)
            att.put(o)
        }
        root.put("att", att)
        return root.toString()
    }

    fun decode(raw: String): SideContent {
        if (raw.startsWith("{\"v\":")) {
            val parsed = runCatching { parse(JSONObject(raw)) }.getOrNull()
            if (parsed != null) return parsed
        }
        return SideContent(LegacyText.toBlocks(raw).ifEmpty { listOf(ParagraphBlock("")) })
    }

    fun plainText(raw: String): String = decode(raw).plainText()

    private fun parse(root: JSONObject): SideContent {
        val blocks = mutableListOf<Block>()
        val arr = root.optJSONArray("blocks") ?: JSONArray()
        for (i in 0 until arr.length()) {
            val o = arr.getJSONObject(i)
            when (o.optString("t")) {
                "p" -> {
                    val text = o.optString("text", "")
                    val spans = mutableListOf<Span>()
                    val sa = o.optJSONArray("spans")
                    if (sa != null) {
                        for (j in 0 until sa.length()) {
                            val so = sa.getJSONObject(j)
                            val type = SpanType.fromKey(so.optString("k")) ?: continue
                            spans += Span(type, so.optInt("s"), so.optInt("e"), so.optInt("c", 0))
                        }
                    }
                    val list = runCatching { ListType.valueOf(o.optString("list", "NONE")) }
                        .getOrDefault(ListType.NONE)
                    blocks += ParagraphBlock(text, Spans.normalize(spans, text.length), list)
                }
                "img" -> blocks += ImageBlock(o.optString("file"))
            }
        }
        if (blocks.isEmpty()) blocks += ParagraphBlock("")
        val attachments = mutableListOf<Attachment>()
        val aa = root.optJSONArray("att") ?: JSONArray()
        for (i in 0 until aa.length()) {
            val o = aa.getJSONObject(i)
            val kind = runCatching { AttachmentKind.valueOf(o.optString("k")) }.getOrNull() ?: continue
            attachments += Attachment(kind, o.optString("file"), o.optString("name"), o.optString("mime"))
        }
        return SideContent(blocks, attachments)
    }
}
