# Retaino – Spaced-repetition flashcards (Kotlin + Jetpack Compose)

## Run it
1. Unzip, then in Android Studio: **File ▸ Open** and choose the `Retaino` folder.
2. Let Gradle sync (needs internet the first time). If Studio offers an AGP/Gradle upgrade, accept it.
3. Pick an emulator or a phone and press **Run ▶**.

Project setup: compileSdk/targetSdk 35 (Android 15), minSdk 26, AGP 8.7.3, Kotlin 2.0.21, Compose BOM 2024.12.01, Room 2.6.1, DataStore, Coil.

## Structure (one file per screen)
```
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

## Known limits
- Login/Sign-up is local to the device (password hashed, stored in DataStore). "Continue with Google" and "Forgot password" need a backend (e.g. Firebase Auth) – wired as placeholders.
- Card formatting uses `<b> <i> <u>` tags (toolbar inserts them). One image can be attached to the front. Audio, PDF and link attachments are not implemented.
- FSRS is not implemented (SM-2 only).
