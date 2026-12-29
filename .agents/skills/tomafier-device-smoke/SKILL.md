---
name: tomafier-device-smoke
description: Smoke-test Tomafier on an explicitly selected Android device after UI, settings, lifecycle, or platform-integration changes. Verify navigation, dummy-credential persistence, masking, rotation, keyboard/scrolling, and themes; preserve user data and distinguish implemented features from future milestones.
---

# Tomafier device smoke check

Read [AGENTS.md](../../../AGENTS.md) and [README.md](../../../README.md). Load
[tomafier-verify](../tomafier-verify/SKILL.md) for the build gate and
[android-cli](../android-cli/SKILL.md) for UI inspection.

## Safety and artifact identity

1. Run `adb devices -l`. Explicitly select the target device or emulator via
   `ANDROID_SERIAL`. Ask if selection is ambiguous, the device is unauthorized/locked,
   or a different device is needed. Never bypass the lock screen.
2. Record revision/dirty status, variant, package (`com.tomafier`), version, local APK
   SHA-256, device model/API/build, and input method. Keep device serials and raw evidence
   outside Git. Debug builds are appropriate for functional checks, not performance claims.
3. Check whether the app is already installed. Do not uninstall, clear app data, overwrite
   existing credentials, or replace signing identities without approval. If settings
   contain user data, ask for an isolated test device/profile or permission to replace
   them with dummy values; otherwise mark mutating checks not run. Never reveal, copy,
   log, or photograph real keys to preserve them for later restoration.
4. Ask before changing system settings; when approved, record original rotation and
   theme settings outside Git and restore them even if a test fails. Do not install SDK
   packages, create emulators, change signing, or accept licenses without approval.
5. Run the local gate, then install the intended debug APK with `adb -s "$ANDROID_SERIAL"
   install -r app/build/outputs/apk/debug/app-debug.apk`. Stop on a signing mismatch.
   Obtain `pm path com.tomafier` and compare the installed base APK hash with the local
   APK when identifying the exact tested artifact; keep any pulled APK outside Git.

## Launch and observe

```sh
SERIAL="${ANDROID_SERIAL:?Select the intended device first}"
adb -s "$SERIAL" shell am force-stop com.tomafier
adb -s "$SERIAL" shell am start -W -n com.tomafier/.MainActivity
adb -s "$SERIAL" shell dumpsys window displays
android layout --device="$SERIAL" --pretty
```

Require a successful launch and the focused Tomafier window before injecting input.
On API 37 use `dumpsys window displays` to inspect focus. A successful activity launch
alone can still leave a package-update/SystemUI window visible. Wait and recheck with
bounded retries; do not tap through an unknown screen. Recheck focus after interruptions.

Locate controls from current layout semantics/bounds rather than hard-coded coordinates.
Use screenshots when necessary and visually inspect each before the next UI action.
Keep screenshots/dumps outside Git, using dummy data only; verify field focus before
text entry. Scroll to find missing controls and distinguish a keyboard overlay from a
missing view. Do not change application behavior to make a smoke check pass.

## Settings and lifecycle checks

Use three clearly fake credentials and a recognizable custom model; never call live APIs.

| Scenario | Actions and expected observations |
| --- | --- |
| Launch/navigation | Home opens; enter Settings; app Back and system Back return to Home; reopening Settings works. |
| Defaults | On an empty test installation, three credentials are blank and model is `openai/gpt-6-luna`. Do not assume an existing installation is empty. |
| Edit/masking | Edit all four fields, reveal/re-mask each dummy secret, and verify masked display when reopening. Check displayed text, not just the accessibility password flag. |
| Save/read | Save; require confirmation and no secure-storage error. Navigate away/back and compare values. |
| Process restart | Record PID, force-stop/relaunch, and compare all four persisted values exactly using dummy-only reveal controls. This exercises production DataStore/Tink/Keystore. |
| Background/rotation | Change a draft without saving; background/resume and rotate portrait/landscape. Check draft, destination, layout, and no crash. Do not claim a force-stop tests ordinary process-death restoration. |
| Keyboard/scrolling | Focus inputs, exercise keyboard and scrolling in both orientations, and reach lower fields and Save. Report if keyboard dismissal is required; do not imply all controls remain visible with the IME open. |
| Themes | With permission, exercise light/dark mode; inspect labels, controls, and system-bar legibility. |
| Clear/default | Blank one credential and the model, save, restart; verify the credential stays empty, model defaults, and other dummy credentials are unchanged. |
| Crashes | Inspect relevant app crash/exit records for this run without clearing device-wide logs. Distinguish intentional force-stops from crashes/ANRs. |

## Later milestones and coverage limits

Only execute these after their implementation exists; until then record not implemented:
Share Sheet delivery and malformed text/URL handling; hidden/interactive WebView fallback,
persistent consent cookies and cookie clearing; results sorting/filtering/rematches;
Rotten Tomatoes Custom Tabs; cache/offline/error paths. Use fixtures/fakes where possible;
ask before live requests that incur quota or send article content to a provider.

A modern Android device does not establish API 24 compatibility. Explicitly test a separate API 24
device/emulator, including jsoup/NIO desugaring once added. A debug smoke check does not
verify release runtime, accessibility, full reboot, or Keystore failure/recovery paths.
Use `android-profiler` for performance investigations.

## Report and cleanup

- Record each applicable check as pass/fail/not run with artifact/device/API, input method,
  and evidence location. Report failures before fixing/retesting; distinguish retest results.
- Remove only dummy credentials introduced by this run, restore the agreed default model,
  and verify cleanup after restart. Never clear unrelated user data or system logs.
- Restore approved system-setting changes and finish on Home with no keyboard or ongoing
  gesture. Report any incomplete cleanup or device disconnection.
- Save a concise report under `docs/` without serials, credentials, article content, or
  personal screenshots. Update README coverage accurately; list remaining manual/API 24
  checks. Functional persistence is not a security audit or a performance benchmark.
