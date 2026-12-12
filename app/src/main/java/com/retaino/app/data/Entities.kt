package com.retaino.app.data

import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

object CardState {
    const val NEW = 0
    const val LEARNING = 1
    const val REVIEW = 2
    const val RELEARNING = 3
}

@Entity(tableName = "decks")
data class Deck(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val description: String = "",
    val category: String = "General",
    val colorIndex: Int = 0,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "cards",
    foreignKeys = [
        ForeignKey(
            entity = Deck::class,
            parentColumns = ["id"],
            childColumns = ["deckId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("deckId"), Index("dueAt")]
)
data class Flashcard(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val deckId: Long,
    /** Front / back may contain <b>, <i>, <u> tags (see RichText.kt). */
    val front: String,
    val back: String,
    val imageUri: String? = null,
    // --- scheduling state (SM-2 / Anki style) ---
    val state: Int = CardState.NEW,
    val step: Int = 0,
    val intervalDays: Int = 0,
    val ease: Double = 2.5,
    val dueAt: Long = 0,
    val reps: Int = 0,
    val lapses: Int = 0,
    val lastReviewAt: Long = 0,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "review_logs", indices = [Index("reviewedAt")])
data class ReviewLog(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val cardId: Long,
    val deckId: Long,
    val rating: Int,
    val reviewedAt: Long
)

data class DeckWithStats(
    @Embedded val deck: Deck,
    val cardCount: Int,
    val learnedCount: Int,
    val dueCount: Int
)
