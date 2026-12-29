# Tomafier agent instructions

## Source of truth and scope

Read `README.md` and `docs/api-contracts-2026-12-23.md` before changes. Keep documentation
accurate when behavior, API contracts, or verification status changes.
Do not require a specific AI model/provider to work on this repository.

## Architecture and security

- Single `app` module; package `com.tomafier`; single-activity MVVM, Coroutines/Flow,
  Material 3 Compose; manual dependencies through `AppContainer`.
- Gradle runs on JDK 21; bytecode targets JVM 17. Keep Gradle 8.13, AGP 8.13.2,
  Kotlin/Compose compiler 2.2.21, SDK 36, Build Tools 36.0.0, minSdk 24 unless reviewed.
- Pin dependencies in `gradle/libs.versions.toml`; retain wrapper distribution checksum.
- Settings use DataStore + Google Tink AES-256-GCM with an Android Keystore-protected
  keyset. Fail closed without Keystore; never silently reset credentials on read errors.
- Never commit credentials, signing keys, `local.properties`, or device data. Never log
  credentials or article content. Do not place secrets in SavedStateHandle/rememberSaveable.
- Disable backups/device transfers of local data. No backend or cloud sync.
- No deprecated EncryptedSharedPreferences or unmaintained Readability4J.
- Before changing remote DTOs, check the live OpenRouter OpenAPI, TMDb v3 docs, and
  MDBList batch docs. Maintain the dated contracts in `docs/` and record payload limits.
- Keep serialization configured with `ignoreUnknownKeys = true; explicitNulls = false`.
- Keep jsoup paired with NIO desugaring; explicitly smoke-test it on API 24 once wired in.

## Required checks

```sh
./gradlew spotlessApply --quiet
./gradlew verify assembleDebug --quiet
# Also after build/dependency/R8 changes:
./gradlew assembleRelease --quiet
```

`verify` includes ktfmt/Spotless, Detekt + Compose rules, Android Lint (warnings as
errors), and JVM unit tests. Do not bypass checks with blanket suppressions/baselines.
Only the four documented SDK/dependency update advisories are excluded from Lint.
Detekt 1.23.8/Compose rules 0.4.28 use an older Kotlin parser than the app compiler;
coordinate analysis upgrades before introducing unsupported syntax.

Tests must be deterministic and use fakes/checked-in fixtures. No API keys, live API calls,
sleeps, or device required for JVM tests. A fresh dependency download still needs network;
verification must not make runtime API calls. Release builds are intentionally unsigned.
Report exactly which checks ran and which device checks remain unverified.

## Skills

Load relevant runbooks from `.agents/skills/` on demand; see its [index](.agents/skills/README.md).
Use `tomafier-verify` after changes and `tomafier-device-smoke` for device checks.
Vendor guidance must respect this repository's pinned versions and manual DI;
never add frameworks, upgrade dependencies, or adopt newer APIs solely because a skill suggests it.
Ask before SDK/license/signing changes or destructive device actions; protect existing user data.
Manage official skills with `android skills add <id> --agent=common --project=.` from repo root.
Keep custom instructions separate from vendor files; no global install or duplicate skill directories.
