# BLACK DOT

A lightweight, offline-playable, high-contrast minimalist Android arcade game built natively with **Kotlin**, **Jetpack Compose**, and custom **Canvas** rendering.

## Features

- **Pure Monochrome Design** — Strict black-and-white Swiss minimalist aesthetic using Space Grotesk, Inter, and JetBrains Mono bundled locally.
- **60 FPS Custom Canvas Gameplay** — Allocation-free simulation engine using primitive arrays for attached needles, flying projectiles, geometric particle bursts, expanding ripples, and damped screen shake.
- **Exact Angular Collision Detection** — Dynamic geometric clearance derived from needle head radius and orbit radius, handling `0° / 360°` wraparound accurately.
- **Multiple Modes**
  - **Campaign Levels**: 15 hand-tuned escalating levels with constant, pulsing, swinging, burst, and direction-flipping rotation patterns (continues seamlessly beyond Level 15).
  - **Endless Mode**: Progressive wave survival with escalating speeds and pre-attached obstacles.
  - **Daily Challenge**: Deterministic date-seeded daily puzzle playable completely offline.
- **Unlockable Monochrome Themes** — 5 strictly black-and-white visual editions (`Classic`, `Obsidian`, `Wireframe`, `Facet`, `Eclipse`) unlocked through play.
- **Achievements & Local Persistence** — Powered by Jetpack DataStore Preferences for scores, streaks, unlocked themes, milestones, and audio/haptic preferences.
- **Synthesized Audio** — Lightweight procedural PCM sound effects (shoot tick, ascending hit pluck, collision thud, and level-clear chime) with zero external audio assets and an instant mute toggle.
- **Score Sharing** — Native Android Sharesheet integration (`"I scored X in BLACK DOT. Can you beat me?"`).

## Architecture

```
app/src/main/java/com/example/
├── MainActivity.kt                      # Edge-to-edge host, lifecycle pause, crossfade routing
├── audio/SoundEngine.kt                 # Procedural PCM AudioTrack sound synthesizer
├── data/GamePreferencesRepository.kt    # Jetpack DataStore persistence & unlock logic
├── game/
│   ├── AngularCollision.kt              # Pure zero-allocation angular math & collision check
│   ├── GameEngine.kt                    # 60 FPS simulation loop & pooled VFX state
│   ├── GameModels.kt                    # Modes, phases, themes, achievements, level specs
│   └── LevelGenerator.kt                # Campaign, Endless, and Daily Challenge generators
└── ui/
    ├── BlackDotViewModel.kt             # MVVM coordinator (engine, DataStore, audio, sharing)
    ├── components/
    │   ├── BlackDotRenderer.kt          # Reusable monochrome Canvas drawing primitives
    │   └── MinimalControls.kt           # Tactile spring buttons & sub-screen headers
    ├── screens/
    │   ├── HomeScreen.kt                # Spacious menu with live animated rotating illustration
    │   ├── GameScreen.kt                # Full-bleed Canvas board, HUD, Pause, Clear, Game Over
    │   └── SubScreens.kt                # Settings, Themes, and Milestones screens
    └── theme/                           # Pure monochrome Material 3 theme & bundled fonts
```

## Build Instructions

### Requirements
- Android Studio Ladybug / Meerkat or newer (JDK 11+)
- Android SDK 37 (configured via Gradle)
- Minimum Android version: **Android 7.0 (API 24)**

### Build & Run via Gradle
```bash
# Run local unit tests
./gradlew :app:testDebugUnitTest

# Build debug APK
./gradlew :app:assembleDebug
```

The generated debug APK will be located at:
`app/build/outputs/apk/debug/app-debug.apk`
