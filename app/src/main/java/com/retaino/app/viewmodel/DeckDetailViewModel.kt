package com.retaino.app.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.retaino.app.data.Deck
import com.retaino.app.data.Flashcard
import com.retaino.app.data.Repository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class DeckDetailViewModel(private val repo: Repository, deckId: Long) : ViewModel() {

    val deck: StateFlow<Deck?> =
        repo.observeDeck(deckId).stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    val cards: StateFlow<List<Flashcard>> =
        repo.observeCards(deckId).stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    fun deleteCard(card: Flashcard) {
        viewModelScope.launch { repo.deleteCard(card) }
    }

    fun deleteDeck(onDone: () -> Unit) {
        val d = deck.value ?: return
        viewModelScope.launch {
            repo.deleteDeck(d)
            onDone()
        }
    }
}
