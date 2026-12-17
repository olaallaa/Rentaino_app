Rentaino
Rentaino is an Android flashcard application designed to help users organize what they learn and review it regularly using spaced repetition. Users can create decks, add and format flashcards, study cards, and track their learning activity.

Features
Flashcard organization
- Create and manage flashcard decks.
- View deck details and organize cards into collections.
- Add, edit, and review flashcards.
Flashcard editor
- Format text with options such as bold, italic, underline, colors, and other text effects.
- Add images and audio to flashcards.
- Keep front-side and back-side content and attachments separate.
Spaced repetition
- Review cards using four answer ratings: Again, Hard, Good, and Easy.
- Schedule future reviews based on the selected rating.
- Track study progress and consecutive study days (study streak).
Discover decks
- Search for decks shared by other users and import them into your collection.
- This feature requires a shared-deck data source or backend if it is not already connected.
Profile
- View learning statistics and study streak.
- Access app settings and account actions where supported.

Technology stack
- Language: Kotlin
- UI: Jetpack Compose
- Navigation: Android Navigation
- Local database: Room
- Preferences and lightweight state: DataStore
- Scheduling: App-level spaced-repetition logic
  
  
Architecture
The app follows a layered structure:
Screens (Jetpack Compose + Navigation)
              |
          ViewModels
              |
          Repository
          /    |     \
       Room DataStore Scheduler
- Screens: Display the app UI and collect user interactions.
- ViewModels: Hold screen state and handle UI actions.
- Repository: Provides a central place for reading and saving app data.
- Room: Stores structured local data such as decks, cards, and study history.
- DataStore: Stores lightweight preferences and session-related state.
- Scheduler: Applies the spaced-repetition rules and calculates review timing.

  

The current architecture is designed around local Android storage. Room and DataStore can support the app's on-device data and preferences without requiring a remote service.


Future improvements
- Add automated tests for scheduling calculations and data operations.
- Add reliable backup, restore, and export options.
- Connect a backend for user accounts, shared decks, and cross-device synchronization.
- Improve accessibility and support for different screen sizes.
