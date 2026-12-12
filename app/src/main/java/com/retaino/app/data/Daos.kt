package com.retaino.app.data

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface DeckDao {
    @Query(
        """
        SELECT d.*,
          (SELECT COUNT(*) FROM cards c WHERE c.deckId = d.id) AS cardCount,
          (SELECT COUNT(*) FROM cards c WHERE c.deckId = d.id AND c.state = 2) AS learnedCount,
          (SELECT COUNT(*) FROM cards c WHERE c.deckId = d.id AND c.dueAt <= :endOfDay) AS dueCount
        FROM decks d
        ORDER BY d.createdAt DESC
        """
    )
    fun observeDecks(endOfDay: Long): Flow<List<DeckWithStats>>

    @Query("SELECT * FROM decks WHERE id = :id")
    fun observeDeck(id: Long): Flow<Deck?>

    @Query("SELECT * FROM decks WHERE id = :id")
    suspend fun getDeck(id: Long): Deck?

    @Query("SELECT COUNT(*) FROM decks")
    suspend fun count(): Int

    @Query("SELECT COUNT(*) FROM decks")
    fun observeCount(): Flow<Int>

    @Insert
    suspend fun insert(deck: Deck): Long

    @Delete
    suspend fun delete(deck: Deck)
}

@Dao
interface CardDao {
    @Insert
    suspend fun insert(card: Flashcard): Long

    @Insert
    suspend fun insertAll(cards: List<Flashcard>)

    @Update
    suspend fun update(card: Flashcard)

    @Delete
    suspend fun delete(card: Flashcard)

    @Query("SELECT * FROM cards WHERE deckId = :deckId ORDER BY createdAt DESC, id DESC")
    fun observeByDeck(deckId: Long): Flow<List<Flashcard>>

    @Query("SELECT * FROM cards WHERE id = :id")
    suspend fun getCard(id: Long): Flashcard?

    @Query("SELECT COUNT(*) FROM cards")
    fun observeCount(): Flow<Int>

    @Query("SELECT * FROM cards WHERE deckId = :deckId AND state IN (1, 3) AND dueAt <= :until ORDER BY dueAt")
    suspend fun dueLearning(deckId: Long, until: Long): List<Flashcard>

    @Query("SELECT * FROM cards WHERE deckId = :deckId AND state = 2 AND dueAt <= :until ORDER BY dueAt")
    suspend fun dueReviews(deckId: Long, until: Long): List<Flashcard>

    @Query("SELECT * FROM cards WHERE deckId = :deckId AND state = 0 ORDER BY id LIMIT :limit")
    suspend fun newCards(deckId: Long, limit: Int): List<Flashcard>
}

@Dao
interface ReviewLogDao {
    @Insert
    suspend fun insert(log: ReviewLog)

    @Query("SELECT reviewedAt FROM review_logs ORDER BY reviewedAt DESC")
    fun observeTimes(): Flow<List<Long>>
}
