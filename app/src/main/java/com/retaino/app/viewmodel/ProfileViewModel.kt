package com.retaino.app.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.retaino.app.data.Repository
import com.retaino.app.util.TimeUtil
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class DayActivity(val label: String, val active: Boolean, val isToday: Boolean)

data class ProfileStats(
    val decks: Int = 0,
    val cards: Int = 0,
    val streak: Int = 0,
    val week: List<DayActivity> = emptyList()
)

class ProfileViewModel(repo: Repository) : ViewModel() {

    val stats: StateFlow<ProfileStats> = combine(
        repo.observeDeckCount(),
        repo.observeCardCount(),
        repo.observeReviewTimes()
    ) { decks, cards, times -> compute(decks, cards, times) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), ProfileStats())

    private fun compute(decks: Int, cards: Int, times: List<Long>): ProfileStats {
        val now = System.currentTimeMillis()
        val days = times.map { TimeUtil.startOfDay(it) }.toHashSet()

        // Streak: consecutive days with a review, ending today (or yesterday if nothing reviewed yet today)
        var cursor = TimeUtil.startOfDay(now)
        if (cursor !in days) cursor = TimeUtil.startOfDayPlus(now, -1)
        var streak = 0
        while (cursor in days) {
            streak++
            cursor = TimeUtil.startOfDayPlus(cursor, -1)
        }

        val fmt = SimpleDateFormat("EEE", Locale.getDefault())
        val today = TimeUtil.startOfDay(now)
        val week = (6 downTo 0).map { back ->
            val day = TimeUtil.startOfDayPlus(now, -back)
            DayActivity(fmt.format(Date(day)), day in days, day == today)
        }
        return ProfileStats(decks, cards, streak, week)
    }
}
