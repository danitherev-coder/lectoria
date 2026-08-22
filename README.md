# Lectoria

A local-first Android reading app for books and documents. No backend, no accounts, no cloud sync — your library and reading progress stay on your device.

## V0.1 — Bootstrap

This version establishes the architectural foundation per the project specification (`docs/PROJECT_SPEC.md`):

- Kotlin + Jetpack Compose + Material 3, single-Activity architecture
- Navigation Compose with two destinations: **Biblioteca** (Library) and **Ajustes** (Settings)
- Dependency injection via Hilt (`@HiltAndroidApp` → `@AndroidEntryPoint` → `@HiltViewModel`)
- Unidirectional data flow: `LibraryViewModel` exposes `StateFlow<LibraryUiState>` backed by an in-memory `LibraryRepository`
- Library screen renders an empty state until import lands in a later version

Readers, persistence (Room/DataStore), and file import (SAF) are intentionally out of scope for V0.1 — they arrive in later versions per the roadmap.

## Requirements

- Android Studio with AGP 9.3.1+
- JDK as configured by the Gradle toolchain (see `gradle/libs.versions.toml`)
- minSdk 24, targetSdk 37

## Build & Run

```bash
./gradlew assembleDebug        # build the debug APK
./gradlew testDebugUnitTest    # run unit tests
```

Or open the project in Android Studio and run the `app` configuration on a device/emulator.

## Architecture

Single `:app` Gradle module, package-by-layer:

```
com.danitherev.lectoria
├── core/model            # Book (V0.1 subset: id + title)
├── data/repository       # LibraryRepository + InMemoryLibraryRepository
├── feature/library       # LibraryScreen, LibraryViewModel, LibraryUiState
├── feature/settings      # SettingsScreen (placeholder)
├── injection             # Hilt modules (@Binds bindings)
└── navigation            # LectoriaNavHost + routes
```

Gradle module splits happen only when the code genuinely justifies them.

## Roadmap

See `docs/PROJECT_SPEC.md` — V0.1 bootstrap → V0.2 persistence → ... → V1.0 first stable release. One functional version at a time.
