package com.retaino.app.ui.editor

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AttachFile
import androidx.compose.material.icons.filled.FormatBold
import androidx.compose.material.icons.filled.FormatColorText
import androidx.compose.material.icons.filled.FormatItalic
import androidx.compose.material.icons.filled.FormatListBulleted
import androidx.compose.material.icons.filled.FormatListNumbered
import androidx.compose.material.icons.filled.FormatUnderlined
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.LibraryMusic
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.retaino.app.data.ListType
import com.retaino.app.data.SpanType

private val Palette: List<Int> = listOf(
    0xFFE5484D.toInt(), // red
    0xFFF08A24.toInt(), // orange
    0xFF2FA866.toInt(), // green
    0xFF2F80ED.toInt(), // blue
    0xFF9B51E0.toInt(), // purple
    0xFFE0559C.toInt(), // pink
    0xFF8A8F98.toInt()  // gray
)

/**
 * The ONE formatting toolbar of the editor. It always acts on [side] (the active Front/Back area).
 * Scrolls horizontally when the screen is narrow.
 */
@Composable
fun FormattingToolbar(
    side: SideState,
    onInsertImage: () -> Unit,
    onInsertAudio: () -> Unit,
    onRecordAudio: () -> Unit,
    onAttachFile: () -> Unit,
    modifier: Modifier = Modifier
) {
    val scheme = MaterialTheme.colorScheme
    val style = side.styleOfFocus()
    val list = side.listOfFocus()
    var colorMenu by remember { mutableStateOf(false) }

    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = scheme.primaryContainer.copy(alpha = 0.6f)),
        border = BorderStroke(1.dp, scheme.outlineVariant)
    ) {
        Row(
            modifier = Modifier
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 6.dp, vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            ToolButton(Icons.Filled.FormatBold, "Bold", style.bold) { side.toggleStyle(SpanType.BOLD) }
            ToolButton(Icons.Filled.FormatItalic, "Italic", style.italic) { side.toggleStyle(SpanType.ITALIC) }
            ToolButton(Icons.Filled.FormatUnderlined, "Underline", style.underline) {
                side.toggleStyle(SpanType.UNDERLINE)
            }

            Box {
                IconButton(onClick = { colorMenu = true }) {
                    Box(contentAlignment = Alignment.BottomCenter) {
                        Icon(
                            Icons.Filled.FormatColorText,
                            contentDescription = "Text color",
                            tint = scheme.onSurface
                        )
                        Box(
                            Modifier
                                .width(18.dp)
                                .height(3.dp)
                                .clip(RoundedCornerShape(2.dp))
                                .background(style.color?.let { Color(it) } ?: scheme.outline)
                        )
                    }
                }
                DropdownMenu(expanded = colorMenu, onDismissRequest = { colorMenu = false }) {
                    Column(Modifier.padding(horizontal = 12.dp, vertical = 6.dp)) {
                        Text(
                            "Text color",
                            style = MaterialTheme.typography.labelMedium,
                            color = scheme.onSurfaceVariant
                        )
                        Row(
                            Modifier.padding(top = 8.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            // Default colour (removes colour)
                            Box(
                                Modifier
                                    .size(30.dp)
                                    .clip(CircleShape)
                                    .background(scheme.surface)
                                    .border1(scheme.outline)
                                    .clickable {
                                        side.applyColor(null)
                                        colorMenu = false
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                Text("A", fontWeight = FontWeight.Bold, color = scheme.onSurface)
                            }
                            Palette.forEach { c ->
                                Box(
                                    Modifier
                                        .size(30.dp)
                                        .clip(CircleShape)
                                        .background(Color(c))
                                        .clickable {
                                            side.applyColor(c)
                                            colorMenu = false
                                        }
                                )
                            }
                        }
                    }
                }
            }

            Divider()
            ToolButton(Icons.Filled.FormatListBulleted, "Bulleted list", list == ListType.BULLET) {
                side.toggleList(ListType.BULLET)
            }
            ToolButton(Icons.Filled.FormatListNumbered, "Numbered list", list == ListType.NUMBERED) {
                side.toggleList(ListType.NUMBERED)
            }

            Divider()
            ToolButton(Icons.Filled.Image, "Insert images", false, onInsertImage)
            ToolButton(Icons.Filled.LibraryMusic, "Insert audio file", false, onInsertAudio)
            ToolButton(Icons.Filled.Mic, "Record audio", false, onRecordAudio)
            ToolButton(Icons.Filled.AttachFile, "Attach file", false, onAttachFile)
        }
    }
}

private fun Modifier.border1(color: Color): Modifier =
    this.then(Modifier.border(1.dp, color, CircleShape))

@Composable
private fun ToolButton(icon: ImageVector, description: String, active: Boolean, onClick: () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    IconButton(
        onClick = onClick,
        colors = IconButtonDefaults.iconButtonColors(
            containerColor = if (active) scheme.primary else Color.Transparent,
            contentColor = if (active) scheme.onPrimary else scheme.onSurface
        )
    ) {
        Icon(icon, contentDescription = description)
    }
}

@Composable
private fun Divider() {
    Box(
        Modifier
            .padding(horizontal = 6.dp)
            .width(1.dp)
            .height(24.dp)
            .background(MaterialTheme.colorScheme.outlineVariant)
    )
}
