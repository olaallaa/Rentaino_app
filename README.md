# Retaino – Spaced-repetition flashcards (Kotlin + Jetpack Compose)

## Structure 

app/src/main/java/com/retaino/app/
  MainActivity.kt, RetainoApp.kt
  data/        Entities, Daos, RetainoDatabase, Repository, UserPrefs, DiscoverCatalog, AppContainer
  scheduler/   Scheduler.kt        <- Again / Hard / Good / Easy logic (Anki SM-2 defaults)
  viewmodel/   Session, Decks, DeckDetail, Study, Profile ViewModels
  ui/theme/    Color.kt, Theme.kt  <- light-blue palette, light + dark
  ui/components/  Common.kt, RichText.kt
  ui/navigation/  Navigation.kt
  ui/screens/  WelcomeScreen, LoginScreen, SignUpScreen, MainScreen (bottom nav),
               DecksScreen, DiscoverScreen, ProfileScreen, SettingsScreen,
               NewDeckScreen, AddCardScreen, DeckDetailScreen, StudyScreen
```

## Scheduling (Scheduler.kt)
New card (steps 1 min → 10 min): Again 1 min · Hard 5.5 min (shown "5 min") · Good 10 min (Good again → 1 day) · Easy 4 days.
Review card: Again → relearn in 10 min, interval 1 day, ease −20% · Hard ×1.2, ease −15% · Good ×2.5 · Easy ×2.5×1.3, ease +15%.
Example, 10-day card: Hard 12 · Good 25 · Easy 33 days. A ±5 % random fuzz is applied to applied intervals ≥ 7 days.
Review *timing* (due date) is stored per card; the *order* of cards in a session is: learning → due reviews → new (max 20 new per session).

