package com.retaino.app.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.retaino.app.data.Deck
import com.retaino.app.data.DeckWithStats
import com.retaino.app.data.DiscoverDeck
import com.retaino.app.data.Repository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class DecksViewModel(private val repo: Repository) : ViewModel() {

    val decks: StateFlow<List<DeckWithStats>> =
        repo.observeDecks().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    fun createDeck(name: String, description: String, onCreated: (Long) -> Unit) {
        viewModelScope.launch { onCreated(repo.createDeck(name, description)) }
    }

    fun deleteDeck(deck: Deck) {
        viewModelScope.launch { repo.deleteDeck(deck) }
    }

    fun addCard(deckId: Long, front: String, back: String, imageUri: String?, onDone: () -> Unit) {
        viewModelScope.launch {
            repo.addCard(deckId, front, back, imageUri)
            onDone()
        }
    }

    fun addDiscoverDeck(item: DiscoverDeck, onDone: () -> Unit) {
        viewModelScope.launch {
            repo.addDiscoverDeck(item)
            onDone()
        }
    }
}
