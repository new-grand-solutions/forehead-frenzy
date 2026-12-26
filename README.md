# Forehead Frenzy (Android)

Kotlin + Jetpack Compose party game. Hold the phone to your forehead; tilt down = correct, tilt up = pass.

## Deck data (hosted externally)
Set the URL in `gradle.properties` (`decksUrl=`) or build with `-PdecksUrl=https://...`.
Format: see `docs/decks.example.json`. A ready-to-host production set is in `docs/decks.json` (26 decks, 3,300+ words); upload it to the URL you set.

Load rules (`data/DeckRepository.kt`):
1. Cached JSON younger than 24h -> use it, no network.
2. No cache, or cache older than 24h -> download from the server, validate, cache.
3. Download fails -> use the old cache; with no cache at all, use `assets/decks_fallback.json` (a copy of `docs/decks.json`, so all categories still work offline).
The "Refresh" button on the deck screen forces a download.

## Build
Open this folder in Android Studio and run, or: `gradle assembleDebug` (JDK 17+, Android SDK 34).

## Structure
- `data/` JSON parsing, cache + refresh logic, deck ViewModel
- `game/` round state machine (countdown, timer, scoring), accelerometer tilt detector
- `ui/` Compose screens; `MainActivity.kt` navigation: home -> decks -> game -> results
