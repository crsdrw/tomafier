# Tomafier

A personal Android app for turning article recommendations into a watchlist with
TMDb posters and Rotten Tomatoes critics/audience scores. No backend or cloud sync.

## Overview

Tomafier accepts a shared article URL (via Android Share Sheet `ACTION_SEND`), a pasted
URL, or pasted article text. Choose **Movies** or **TV Shows**, and the app extracts the
recommended entries, matches them against TMDb, fetches Rotten Tomatoes critics
(Tomatometer) and audience (Popcornmeter) scores from MDBList, and caches results locally
in Room for offline viewing.

- **Home:** URL or raw-text input, Movies/TV toggle, and offline recent article history.
- **Article loader:** hidden WebView with persistent first-party cookies and an interactive
  **View / Unblock Page** fallback for consent banners or challenge pages.
- **Results:** TMDb posters, score sorting and filtering, per-title TMDb rematch (with
  Movie/TV switching), and Rotten Tomatoes links opened in Android Custom Tabs.
- **Settings:** Tink-encrypted API keys and configurable OpenRouter model ID, plus controls
  to clear cached ratings or Tomafier's WebView cookies.

See the [verified API contracts](docs/api-contracts-2026-12-23.md) for endpoints, payloads,
and limits.

## Prerequisites

- JDK **21** to run Gradle (application bytecode targets JVM **17**).
- Android SDK command-line tools; Android Studio is optional.
- SDK Platform **36**, Build Tools **36.0.0**, and platform-tools.
- Set `ANDROID_HOME` to your SDK directory, or create an untracked `local.properties`
  with `sdk.dir=/absolute/path/to/Android/sdk`.

Example macOS setup (adjust JDK/SDK paths for your machine):

```sh
export JAVA_HOME="$(/usr/libexec/java_home -v 21)"
export ANDROID_HOME="$HOME/Library/Android/sdk"
export PATH="$ANDROID_HOME/cmdline-tools/latest/bin:$ANDROID_HOME/platform-tools:$PATH"
sdkmanager 'platforms;android-36' 'build-tools;36.0.0' 'platform-tools'
sdkmanager --licenses
```

Gradle **8.13** is included via the checked-in wrapper and SHA-256-verified distribution.
AGP **8.13.2**, Kotlin/Compose compiler **2.2.21**, and all direct dependency versions are
pinned in `gradle/libs.versions.toml`. Package `com.tomafier`; minSdk **24**,
compileSdk/targetSdk **36**. HTML cleaning uses [jsoup 1.24.1](https://jsoup.org/download)
with `desugar_jdk_libs_nio` **2.1.5**, as required by jsoup on Android. Poster loading uses
Coil **3.3.0** and external links use AndroidX Browser **1.9.0** for Custom Tabs.

## Build and verification

```sh
./gradlew spotlessApply --quiet            # ktfmt kotlinlangStyle
./gradlew verify assembleDebug --quiet     # required milestone gate
./gradlew assembleRelease --quiet          # required after build/dependency/R8 changes
./gradlew installDebug --quiet             # connected device/emulator required
```

`verify` runs:

- Spotless/ktfmt checks for Kotlin and Gradle Kotlin DSL.
- Detekt **1.23.8** with Compose rules **0.4.28**.
- Android Lint, with warnings as errors and no baseline.
- Deterministic JVM unit tests, without API keys, external services, or a device.

Only update advisories (`OldTargetApi`, `AndroidGradlePluginVersion`, `GradleDependency`,
`NewerVersionAvailable`) are excluded from Lint: pinned versions are intentional and
updates are reviewed separately. The first build needs network to download Gradle,
dependencies, and SDK tools; tests do not make runtime network calls.

CI runs the same gate plus release assembly on pushes to `main` and pull requests.
Reports are under `app/build/reports/`; APKs:

- `app/build/outputs/apk/debug/app-debug.apk`
- `app/build/outputs/apk/release/app-release-unsigned.apk`

Release uses R8 and resource shrinking. Production signing is deliberately not configured.

## Settings and local security

Open **Settings** from Home to enter an OpenRouter API key, model ID (default
`openai/gpt-6-luna`), TMDb read access token, and MDBList API key. Press **Save settings**;
blank credentials remove their previous values. Existing saved model IDs are kept; clear
the model field and save to use the current default.
New analyses check for missing credentials before opening an article or making a catalog
request. Cached articles can be opened without any credentials. Settings also lets you
clear cached ratings without removing history or matches, or clear Tomafier’s WebView
cookies without affecting the browser’s cookies.

All four fields are encrypted using Google Tink AES-256-GCM before writing to Preferences
DataStore. The keyset is protected by an Android Keystore master key in app-private storage.
Field-specific associated data binds each value to its setting name. Secure storage fails
closed if Keystore is unavailable; unreadable settings are not silently reset. Secret fields
are masked by default and are not placed in saved instance state or logged. Backups and
Android device transfers are disabled/excluded. Uninstalling or clearing app data removes
settings; re-enter keys after reinstalling. This does not protect against a compromised
OS, an unlocked malicious runtime, or third-party keyboard capture.

Persistence tests use an opaque fake cipher to verify the DataStore boundary and atomic
failure handling; they are not a substitute for testing Android Keystore on a device.

## Article pipeline and cache

To analyze an article, share it from a browser or paste its URL on Home, choose **Movies**
or **TV Shows**, then tap **Analyze**. WebView upgrades HTTP inputs to HTTPS and blocks
non-HTTPS navigation. It keeps first-party cookies locally; if the page is unreadable,
try **View / Unblock Page** and **Extract from this page**, or paste the text directly.
Do not enter passwords in the embedded page.

The repository sends cleaned article text (heading-preserving Markdown capped at 32,000
characters) to OpenRouter using structured JSON outputs, resolves titles and years via
TMDb (retrying once without year when a constrained query returns no hits), and sends only
resolved TMDb IDs to MDBList in batches of up to 200 per media type. It does not save
article text or HTTP responses.

Ratings are displayed as **Fresh / Upright** (`>= 60`), **Rotten / Spilled** (`< 60`), or
`N/A` when missing. Rotten Tomatoes links accept canonical `https://www.rottentomatoes.com/`
URLs and `/m/` or `/tv/` paths, falling back to an encoded search URL in Custom Tabs.

The app-private Room database (not separately encrypted) stores three tables:
`articles` (URL, title, media type, timestamp), `media_items` (TMDb ID, canonical metadata,
poster path, critics/audience scores, RT URL, update timestamp), and `article_items`
(article position, extracted title/year, resolved TMDb ID, and `isManualMatch` so automatic
refreshes preserve manual rematches). The same URL can have separate movie and TV entries.
Cached results can be read without credentials or network. If a ratings request fails, the
repository returns available titles, posters, and cached ratings with a warning instead of
discarding results. **Refresh ratings** checks missing or stale scores without reopening
the article; fresh scores are kept for seven days to protect quota.

Tests use synthetic JSON, intercepted HTTP requests without sockets, a fake cache, and an
injected clock. Device testing of actual Room persistence and API interoperability remains
pending. Room's versioned schema is checked in under [`app/schemas/`](app/schemas/).

## Structure

```text
app/src/main/java/com/tomafier/
├── MainActivity.kt                 # Single activity + Android text share intake
├── TomafierApp.kt                  # Application and manual AppContainer
├── data/html/                      # jsoup HTML-to-Markdown cleaner
├── data/local/db/                  # Room entities, DAOs, cache transactions
├── data/local/prefs/               # SettingsStore, settings model, Tink adapter
├── data/remote/                    # Retrofit clients and Kotlin serialization DTOs
├── data/repository/                # Matching, batching, cache orchestration
├── domain/model/                   # Article and media result models
├── domain/util/                    # Title normalization and Rotten Tomatoes URL builder
└── ui/
    ├── home/                       # Article input and offline history
    ├── results/                    # Result cards, sort/filter, rematch and Custom Tabs
    ├── webview/                    # Hidden loader and interactive extraction fallback
    ├── settings/                   # Settings ViewModel and Compose form
    └── theme/                      # Light/dark Material 3 theme
app/src/test/java/com/tomafier/      # Deterministic JVM tests
app/src/test/resources/             # Synthetic HTML and API JSON fixtures
config/detekt/                      # Compose-aware static analysis configuration
```

## Device testing

**API 24 runtime verification remains pending.** Explicitly exercise `jsoup`/NIO desugaring
through the URL pipeline on an API 24 device or emulator; neither JVM tests nor APK builds
verify that runtime. Full end-to-end checks for successful WebView extraction, persistent
cookies, enriched results, rematch, and Custom Tabs also remain recommended on a physical
device.

Checklist for manual device checks:

1. Install the debug APK and open Settings.
2. Enter dummy keys and a custom model, toggle visibility, save, navigate back, and reopen.
3. Force-stop/relaunch the app; confirm settings persist.
4. Rotate/background the app while editing; verify layout, keyboard/scrolling, and no crash.
5. Confirm blanking a key and saving removes it after relaunch; test light/dark mode.
6. Verify Share Sheet delivery, WebView fallback/cookies, results sorting/filtering, rematch,
   and Rotten Tomatoes Custom Tabs.
7. Repeat on API 24 and a current Android version. Never use real keys in screenshots/logs.

## Development skills

Seven project-local runbooks live in [`.agents/skills/`](.agents/skills/README.md): five
Google Android skills plus `tomafier-verify` and `tomafier-device-smoke`. They add agent
instructions, not application dependencies. See the index for usage and update commands.

Read [AGENTS.md](AGENTS.md) for durable development and verification rules.

## License

Tomafier is licensed under the [MIT License](LICENSE). The five vendored Google Android
skills under `.agents/skills/` retain their upstream Apache 2.0 `LICENSE.txt` files.
