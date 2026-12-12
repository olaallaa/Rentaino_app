package com.retaino.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.retaino.app.data.CardState
import com.retaino.app.data.Flashcard
import com.retaino.app.scheduler.Scheduler
import com.retaino.app.ui.components.PrimaryButton
import com.retaino.app.ui.components.SecondaryButton
import com.retaino.app.data.RichCodec
import com.retaino.app.util.TimeUtil
import com.retaino.app.viewmodel.DeckDetailViewModel
import java.text.DateFormat
import java.util.Date

@Composable
fun DeckDetailScreen(
    viewModel: DeckDetailViewModel,
    onBack: () -> Unit,
    onStudy: () -> Unit,
    onAddCard: () -> Unit,
    onEditCard: (Long) -> Unit
) {
    val deck by viewModel.deck.collectAsState()
    val cards by viewModel.cards.collectAsState()
    val scheme = MaterialTheme.colorScheme
    var confirmDelete by remember { mutableStateOf(false) }

    val endOfDay = remember { TimeUtil.endOfDay() }
    val dueCount = cards.count { it.dueAt <= endOfDay }
    val learned = cards.count { it.state == CardState.REVIEW }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .systemBarsPadding()
            .padding(horizontal = 16.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
            }
            Text(
                deck?.name.orEmpty(),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            IconButton(onClick = { confirmDelete = true }) {
                Icon(Icons.Filled.Delete, contentDescription = "Delete deck")
            }
        }

        if (!deck?.description.isNullOrBlank()) {
            Text(
                deck?.description.orEmpty(),
                color = scheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 12.dp)
            )
            Spacer(Modifier.height(8.dp))
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            StatBox("Cards", cards.size.toString(), Modifier.weight(1f))
            StatBox("Due today", dueCount.toString(), Modifier.weight(1f))
            StatBox("Learned", learned.toString(), Modifier.weight(1f))
        }
        Spacer(Modifier.height(14.dp))
        PrimaryButton(
            text = if (dueCount > 0) "Study now ($dueCount)" else "Nothing due \u2013 study anyway",
            onClick = onStudy,
            enabled = cards.isNotEmpty()
        )
        Spacer(Modifier.height(8.dp))
        SecondaryButton("Add Card", onClick = onAddCard, icon = Icons.Filled.Add)
        Spacer(Modifier.height(14.dp))

        if (cards.isEmpty()) {
            Text("This deck has no cards yet.", color = scheme.onSurfaceVariant, modifier = Modifier.padding(8.dp))
        }

        LazyColumn(
            contentPadding = PaddingValues(bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(cards, key = { it.id }) { c ->
                CardRow(c, onClick = { onEditCard(c.id) }, onDelete = { viewModel.deleteCard(c) })
            }
        }
    }

    if (confirmDelete) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text("Delete deck?") },
            text = { Text("This deletes \"${deck?.name.orEmpty()}\" and all ${cards.size} cards in it.") },
            confirmButton = {
                TextButton(onClick = {
                    confirmDelete = false
                    viewModel.deleteDeck(onBack)
                }) { Text("Delete", color = scheme.error) }
            },
            dismissButton = { TextButton(onClick = { confirmDelete = false }) { Text("Cancel") } }
        )
    }
}

@Composable
private fun StatBox(label: String, value: String, modifier: Modifier) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                value,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onPrimaryContainer
            )
            Text(
                label,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onPrimaryContainer
            )
        }
    }
}

@Composable
private fun CardRow(card: Flashcard, onClick: () -> Unit, onDelete: () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    val preview = remember(card.id, card.front) {
        RichCodec.plainText(card.front).ifBlank { "(image or attachment)" }
    }
    Card(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = scheme.surface),
        border = BorderStroke(1.dp, scheme.outlineVariant)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 14.dp, top = 6.dp, bottom = 6.dp, end = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(Modifier.weight(1f)) {
                Text(preview, maxLines = 2, overflow = TextOverflow.Ellipsis)
                Spacer(Modifier.height(2.dp))
                Text(
                    statusText(card),
                    style = MaterialTheme.typography.bodySmall,
                    color = scheme.onSurfaceVariant
                )
            }
            Spacer(Modifier.width(4.dp))
            IconButton(onClick = onDelete) {
                Icon(Icons.Filled.Delete, contentDescription = "Delete card", tint = scheme.onSurfaceVariant)
            }
        }
    }
}

private fun statusText(c: Flashcard): String = when (c.state) {
    CardState.NEW -> "New"
    CardState.LEARNING -> "Learning"
    CardState.RELEARNING -> "Relearning"
    else -> "Review \u00B7 next " + DateFormat.getDateInstance(DateFormat.MEDIUM).format(Date(c.dueAt)) +
        " (" + Scheduler.formatDays(c.intervalDays) + ")"
}
