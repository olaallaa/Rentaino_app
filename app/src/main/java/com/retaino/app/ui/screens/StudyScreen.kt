package com.retaino.app.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.retaino.app.scheduler.Rating
import com.retaino.app.ui.components.PrimaryButton
import com.retaino.app.ui.components.isAppDark
import com.retaino.app.ui.components.RichContentView
import com.retaino.app.data.RichCodec
import com.retaino.app.viewmodel.StudyViewModel
import com.retaino.app.viewmodel.appViewModel

@Composable
fun StudyScreen(deckId: Long, onClose: () -> Unit) {
    val vm = appViewModel { StudyViewModel(it.repository, deckId) }
    val ui by vm.ui.collectAsState()
    val scheme = MaterialTheme.colorScheme

    Column(
        modifier = Modifier
            .fillMaxSize()
            .systemBarsPadding()
            .padding(horizontal = 16.dp)
    ) {
        // Header
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onClose) {
                Icon(Icons.Filled.Close, contentDescription = "Close")
            }
            Text(
                ui.deckName,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                textAlign = TextAlign.Center,
                maxLines = 1,
                modifier = Modifier.weight(1f)
            )
            Text(
                if (ui.total > 0 && !ui.finished) "${ui.position} / ${ui.total}" else "",
                style = MaterialTheme.typography.labelLarge,
                color = scheme.onSurfaceVariant,
                modifier = Modifier.width(56.dp),
                textAlign = TextAlign.End
            )
        }
        LinearProgressIndicator(
            progress = { ui.progress },
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(CircleShape),
            trackColor = scheme.surfaceVariant
        )
        Spacer(Modifier.height(16.dp))

        val card = ui.current
        when {
            ui.loading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text("Loading...", color = scheme.onSurfaceVariant)
            }

            ui.finished || card == null -> FinishedView(ui.total, onClose)

            else -> {
                // Card
                Card(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    shape = RoundedCornerShape(24.dp),
                    colors = CardDefaults.cardColors(containerColor = scheme.surface),
                    border = BorderStroke(1.dp, scheme.outlineVariant)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState())
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        val frontContent = remember(card.id, card.front) { RichCodec.decode(card.front) }
                        val backContent = remember(card.id, card.back) { RichCodec.decode(card.back) }
                        RichContentView(frontContent, fontSize = 22.sp)
                        if (ui.revealed) {
                            Spacer(Modifier.height(20.dp))
                            HorizontalDivider(color = scheme.outlineVariant)
                            Spacer(Modifier.height(20.dp))
                            RichContentView(backContent, fontSize = 20.sp)
                        }
                    }
                }
                Spacer(Modifier.height(14.dp))

                // Status chip
                Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                    Surface(shape = CircleShape, color = scheme.primaryContainer) {
                        Text(
                            ui.statusLabel,
                            style = MaterialTheme.typography.labelMedium,
                            color = scheme.onPrimaryContainer,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                        )
                    }
                }
                Spacer(Modifier.height(14.dp))

                if (!ui.revealed) {
                    FilledTonalButton(
                        onClick = { vm.reveal() },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(56.dp),
                        shape = RoundedCornerShape(28.dp)
                    ) {
                        Icon(Icons.Filled.Visibility, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text("Reveal Answer", fontWeight = FontWeight.SemiBold)
                    }
                } else {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        RatingButton(Rating.AGAIN, ui.previews[Rating.AGAIN].orEmpty(), Modifier.weight(1f)) { vm.answer(Rating.AGAIN) }
                        RatingButton(Rating.HARD, ui.previews[Rating.HARD].orEmpty(), Modifier.weight(1f)) { vm.answer(Rating.HARD) }
                    }
                    Spacer(Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        RatingButton(Rating.GOOD, ui.previews[Rating.GOOD].orEmpty(), Modifier.weight(1f)) { vm.answer(Rating.GOOD) }
                        RatingButton(Rating.EASY, ui.previews[Rating.EASY].orEmpty(), Modifier.weight(1f)) { vm.answer(Rating.EASY) }
                    }
                }
                Spacer(Modifier.height(12.dp))
            }
        }
    }
}

@Composable
private fun RatingButton(rating: Rating, interval: String, modifier: Modifier, onClick: () -> Unit) {
    val dark = isAppDark()
    val color = when (rating) {
        Rating.AGAIN -> if (dark) Color(0xFFFF8A8F) else Color(0xFFC62F35)
        Rating.HARD -> if (dark) Color(0xFFFFB454) else Color(0xFFB35C00)
        Rating.GOOD -> if (dark) Color(0xFF5FD493) else Color(0xFF1E7F4F)
        Rating.EASY -> if (dark) Color(0xFF7DB8FF) else Color(0xFF1459B8)
    }
    Surface(
        onClick = onClick,
        modifier = modifier.height(72.dp),
        shape = RoundedCornerShape(18.dp),
        color = color.copy(alpha = if (dark) 0.18f else 0.12f),
        border = BorderStroke(1.dp, color.copy(alpha = 0.5f))
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text(rating.label, color = color, fontWeight = FontWeight.Bold, fontSize = 17.sp)
            Text(interval, color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
        }
    }
}

@Composable
private fun FinishedView(total: Int, onClose: () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    Column(
        modifier = Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(
            Icons.Filled.CheckCircle, contentDescription = null,
            tint = scheme.primary, modifier = Modifier.size(88.dp)
        )
        Spacer(Modifier.height(16.dp))
        Text(
            if (total == 0) "Nothing due right now" else "Session complete!",
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold
        )
        Spacer(Modifier.height(6.dp))
        Text(
            if (total == 0) "Come back later \u2013 your next cards are scheduled."
            else "You reviewed $total card${if (total == 1) "" else "s"}.",
            color = scheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(28.dp))
        PrimaryButton("Done", onClick = onClose)
    }
}
