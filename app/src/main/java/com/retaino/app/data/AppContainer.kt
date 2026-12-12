package com.retaino.app.data

import android.content.Context

/** Very small manual dependency container (no Hilt needed). */
class AppContainer(context: Context) {
    private val database = RetainoDatabase.create(context)
    val prefs = UserPrefs(context)
    val media = MediaStorage(context.applicationContext)
    val repository = Repository(database.deckDao(), database.cardDao(), database.logDao(), prefs)
}
