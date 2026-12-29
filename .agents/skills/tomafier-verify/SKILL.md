---
name: tomafier-verify
description: Format Tomafier and run its local verification gate after source, test, manifest, or build changes. Diagnose Spotless, Detekt/Compose, Android Lint, JVM test, and release-shrinking failures without weakening checks.
---

# Verify Tomafier

Read [AGENTS.md](../../../AGENTS.md) and [README.md](../../../README.md).
Run commands from the repository root. Use JDK 21, JVM 17 targets, and the pinned
SDK/toolchain; locate the SDK through `ANDROID_HOME` or untracked `local.properties`.

## Required gate

1. Inspect `git status --short` and preserve unrelated user changes.
2. Run `./gradlew spotlessApply --quiet`; inspect the formatting diff.
3. Run `./gradlew verify assembleDebug --quiet`.
4. After build, dependency, manifest, or R8 changes, also run
   `./gradlew assembleRelease --quiet`. The release APK is unsigned; this does not
   verify release runtime behavior or production signing.
5. After fixes, rerun the affected checks and the full gate. Report actual exit
   statuses and any checks not run; never equate an invoked command with a pass.

`verify` covers Spotless/ktfmt, Detekt with Compose rules, Android Lint with warnings
as errors, and JVM tests. Tests require neither a device nor credentials/live APIs.
A first build can still require network for dependencies and SDK tools.

## Failure triage

Capture noisy logs outside Git, preserving the exit status, for example:

```sh
./gradlew verify assembleDebug --console=plain > /tmp/tomafier-verify.log 2>&1
result=$?
tail -n 60 /tmp/tomafier-verify.log
printf 'Gradle exit status: %s\n' "$result"
```

- **Formatting:** apply Spotless, review the diff, then check again.
- **Detekt/Compose:** inspect `app/build/reports/detekt/`. The analysis parser is
  older than the app compiler; do not upgrade or disable rules just to hide failures.
- **Lint:** inspect `app/build/reports/lint-results-debug.{html,xml}`. Preserve warnings
  as errors and the existing narrow update-advisory exclusions; no blanket suppressions
  or lint baseline.
- **JVM tests:** inspect `app/build/reports/tests/testDebugUnitTest/` and
  `app/build/test-results/testDebugUnitTest/`. Use deterministic fixtures/fakes, not
  production credentials, live services, or sleeps.
- **Release/R8:** diagnose the first actionable failure and dependency consumer rules;
  do not add broad keep rules, disable shrinking, or change pinned versions speculatively.
- **Environment/CI:** distinguish JDK, SDK, license, download, or runner setup failures
  from app failures. Ask before SDK installation, license acceptance, or signing changes.

For runtime verification, load [tomafier-device-smoke](../tomafier-device-smoke/SKILL.md).
A build pass is not a device pass, and historical smoke results do not validate new code.
