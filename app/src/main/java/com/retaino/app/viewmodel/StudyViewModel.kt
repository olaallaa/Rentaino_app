package com.retaino.app.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.retaino.app.data.CardState
import com.retaino.app.data.Flashcard
import com.retaino.app.data.Repository
import com.retaino.app.scheduler.Rating
import com.retaino.app.scheduler.Scheduler
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlin.math.min

data class StudyUi(
    val loading: Boolean = true,
    val deckName: String = "",
    val current: Flashcard? = null,
    val revealed: Boolean = false,
    val done: Int = 0,
    val total: Int = 0,
    val previews: Map<Rating, String> = emptyMap(),
    val statusLabel: String = "",
    val finished: Boolean = false
) {
    val position: Int get() = if (total == 0) 0 else min(done + 1, total)
    val progress: Float get() = if (total == 0) 0f else done / total.toFloat()
}

class StudyViewModel(private val repo: Repository, private val deckId: Long) : ViewModel() {

    private val queue = ArrayDeque<Flashcard>()
    private var done = 0
    private var total = 0
    private var deckName = ""
    private var busy = false

    private val _ui = MutableStateFlow(StudyUi())
    val ui: StateFlow<StudyUi> = _ui.asStateFlow()

    init {
        viewModelScope.launch {
            deckName = repo.getDeck(deckId)?.name.orEmpty()
            val cards = repo.loadQueue(deckId)
            queue.addAll(cards)
            total = cards.size
            publish(revealed = false)
        }
    }

    fun reveal() = publish(revealed = true)

    fun answer(rating: Rating) {
        if (busy || queue.isEmpty()) return
        busy = true
        val card = queue.removeFirst()
        viewModelScope.launch {
            val updated = repo.answer(card, rating)
            val stillLearning = updated.state == CardState.LEARNING || updated.state == CardState.RELEARNING
            if (stillLearning && updated.dueAt <= System.currentTimeMillis() + Repository.LEARN_AHEAD_MS) {
                queue.addLast(updated) // comes back later in this session
            } else {
                done++
            }
            busy = false
            publish(revealed = false)
        }
    }

    private fun publish(revealed: Boolean) {
        val current = queue.firstOrNull()
        _ui.value = StudyUi(
            loading = false,
            deckName = deckName,
            current = current,
            revealed = revealed,
            done = done,
            total = total,
            previews = if (current != null) Scheduler.previewLabels(current) else emptyMap(),
            statusLabel = current?.let { status(it) }.orEmpty(),
            finished = current == null
        )
    }

    private fun status(c: Flashcard): String = when (c.state) {
        CardState.NEW -> "New card"
        CardState.LEARNING -> "Learning \u00B7 ${Scheduler.formatMinutes(Scheduler.LEARNING_STEPS_MIN[c.step.coerceIn(0, 1)])} step"
        CardState.RELEARNING -> "Relearning \u00B7 ${Scheduler.formatMinutes(Scheduler.RELEARNING_STEPS_MIN[0])} step"
        else -> "Review \u00B7 interval ${Scheduler.formatDays(c.intervalDays)}"
    }
}
