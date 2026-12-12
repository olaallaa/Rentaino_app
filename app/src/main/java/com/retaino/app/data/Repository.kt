package com.retaino.app.data

import com.retaino.app.scheduler.Rating
import com.retaino.app.scheduler.Scheduler
import com.retaino.app.util.TimeUtil
import kotlinx.coroutines.flow.Flow

class Repository(
    private val decks: DeckDao,
    private val cards: CardDao,
    private val logs: ReviewLogDao,
    private val prefs: UserPrefs
) {
    companion object {
        const val NEW_PER_SESSION = 20
        const val LEARN_AHEAD_MS = 20 * 60_000L
    }

    fun observeDecks(): Flow<List<DeckWithStats>> = decks.observeDecks(TimeUtil.endOfDay())
    fun observeDeck(id: Long): Flow<Deck?> = decks.observeDeck(id)
    suspend fun getDeck(id: Long): Deck? = decks.getDeck(id)
    fun observeCards(deckId: Long): Flow<List<Flashcard>> = cards.observeByDeck(deckId)
    fun observeDeckCount(): Flow<Int> = decks.observeCount()
    fun observeCardCount(): Flow<Int> = cards.observeCount()
    fun observeReviewTimes(): Flow<List<Long>> = logs.observeTimes()

    suspend fun createDeck(name: String, description: String): Long {
        val colorIndex = decks.count() % 6
        return decks.insert(Deck(name = name.trim(), description = description.trim(), colorIndex = colorIndex))
    }

    suspend fun deleteDeck(deck: Deck) = decks.delete(deck)

    suspend fun addCard(deckId: Long, front: String, back: String, imageUri: String?): Long =
        cards.insert(Flashcard(deckId = deckId, front = front, back = back, imageUri = imageUri))

    suspend fun deleteCard(card: Flashcard) = cards.delete(card)

    suspend fun getCard(id: Long): Flashcard? = cards.getCard(id)

    /** Creates a card (cardId < 0) or updates front/back/deck of an existing one. */
    suspend fun saveCard(cardId: Long, deckId: Long, front: String, back: String) {
        val existing = if (cardId >= 0) cards.getCard(cardId) else null
        if (existing == null) {
            cards.insert(Flashcard(deckId = deckId, front = front, back = back))
        } else {
            cards.update(existing.copy(deckId = deckId, front = front, back = back))
        }
    }

    suspend fun addDiscoverDeck(item: DiscoverDeck): Long {
        val id = decks.insert(
            Deck(name = item.name, description = item.description, category = item.category, colorIndex = item.colorIndex)
        )
        cards.insertAll(item.cards.map { Flashcard(deckId = id, front = it.first, back = it.second) })
        return id
    }

    /** Cards for a study session: learning first, then due reviews, then new cards. */
    suspend fun loadQueue(deckId: Long): List<Flashcard> {
        val now = System.currentTimeMillis()
        val learning = cards.dueLearning(deckId, now + LEARN_AHEAD_MS)
        val reviews = cards.dueReviews(deckId, TimeUtil.endOfDay(now))
        val fresh = cards.newCards(deckId, NEW_PER_SESSION)
        return learning + reviews + fresh
    }

    suspend fun answer(card: Flashcard, rating: Rating): Flashcard {
        val now = System.currentTimeMillis()
        val updated = Scheduler.apply(card, rating, now)
        cards.update(updated)
        logs.insert(ReviewLog(cardId = card.id, deckId = card.deckId, rating = rating.value, reviewedAt = now))
        return updated
    }

    suspend fun seedIfNeeded() {
        if (prefs.isSeeded()) return
        if (decks.count() == 0) addDiscoverDeck(DiscoverCatalog.sample)
        prefs.markSeeded()
    }
}
