# Project memory — smart_keyboard_groq

Android custom keyboard (IME), Kotlin + XML, Groq AI streaming.
Target: 2-5 internal users. Source: `$HOME/smart_keyboard_groq`.

## Architecture

- `ime/SmartKeyboardService.kt` — InputMethodService; owns KeyboardView and
  both in-panel sheets; commits text via InputConnection.
- `ime/KeyboardView.kt` — FrameLayout, inflates `keyboard_view.xml`, builds
  QWERTY/number/symbol rows from string-array resources; overlays AI and
  clipboard sheets inside the IME panel (no overlay permission needed).
- `ai/` — Retrofit/OkHttp Groq SSE client, repository, AiViewModel (StateFlow).
- `clipboard/` — ClipboardManager listener, 20-item JSON history, RecyclerView.
- `ui/` — view controllers for the two sheets.
- `util/SecurePrefs.kt` — encrypted API key/model + plain AppPrefs toggles.

## Build / deploy commands

- Cloud build + release: push `main` → `.github/workflows/build-apk.yml` →
  GitHub Releases asset `smart-keyboard-groq.apk`.
- Local (not used on phone): `gradle assembleDebug --no-daemon`.
- Watch build: GitHub API `/repos/<user>/<repo>/actions/runs?per_page=1`.

## Decisions (2026-11-27)

- AGP 8.3.0, Gradle 8.7, Kotlin 1.9.22, JVM 17, minSdk 26, targetSdk 34.
- No Compose/Room/Hilt; XML layouts only.
- Gradle wrapper JAR not committed; CI uses setup-gradle's Gradle 8.7.
- All user-facing strings in `res/values/strings.xml`.
- Deployment path: GitHub Actions → GitHub Releases (OPSI 5 from user spec).

## Current state (2026-12-03)

BUILT + RELEASED. Public repo: github.com/gwcheater1-hash/smart-keyboard-groq.
GitHub Actions build 3 green; APK asset `smart-keyboard-groq.apk` on release
`apk-3`. User installs APK, enables IME, pastes own Groq key in Settings.

### Crash on launch (fix attempt shipped 2026-12-03)

- Installed package `com.smartkeyboard.groq` died immediately after launch.
- `am start -W -S -n com.smartkeyboard.groq/.MainActivity` prints "Starting",
  then `pidof` is empty. DEX classes, Material3 theme chain and resources all
  verified present; no native libs; app is a debug build (`debuggable=true`).
- No stack trace: user build, Termux lacks DUMP/root; `logcat -b crash` empty,
  `dumpsys activity exit-info` denied. Crash logger added in build 4.
- Build 4 (commit 90ab1bd, v1.1) hardens startup:
  - `MainActivity` + `SettingsActivity` now extend `android.app.Activity`
    (removes AppCompat delegate from the launcher path).
  - `androidx.startup.InitializationProvider` removed via `tools:node="remove"`
    (no EmojiCompat / ProfileInstaller / ProcessLifecycle startup).
  - `CrashApp` installs an uncaught handler in `attachBaseContext`; writes
    `Download/smartkeyboard-crash.txt` via MediaStore plus app-private files.
  - SecurePrefs catches `Throwable`, safe getters/setters; clipboard listener
    and IME view creation guarded; IME returns a fallback TextView on failure.
  - AndroidX deps bumped (appcompat 1.7.0, core 1.13.1, lifecycle 2.8.7,
    material 1.12.0); versionCode 2 / versionName 1.1.
- APK: https://github.com/gwcheater1-hash/smart-keyboard-groq/releases/download/apk-4/smart-keyboard-groq.apk
- If still crashing: read `Download/smartkeyboard-crash.txt` and patch root cause.
- Device: Android 16, model V2332, Wi-Fi 192.168.43.54. Wireless debugging unusable;
  `am`/`cmd` launch from Termux also blocked by background-activity restrictions.
- Termux env repair: stale `$PREFIX/lib/libc++_shared.so` (9.2MB) replaced from
  `libc++_30_aarch64.deb` (1.42MB, backup `.bak-old`); adb 1.0.41 + apt 2.8.4 work.

## Decisions (2026-12-03)

- Token now saved in ~/.git-credentials (never commit).
- CI fix: do NOT use android-actions/setup-android@v3 — it runs `sdkmanager tools`
  which is removed from the repo and fails. Use the runner's preinstalled SDK:
  locate sdkmanager, accept licenses, install platforms;android-34 + build-tools.
- Retrofit suspend fun returning ResponseBody: no `.body()` — it returns the body directly.
- Removed Termux `android.aapt2FromMavenOverride` from gradle.properties (broke CI).
- Added 1x network retry on test/stream (onReset clears partial text), 30s timeouts,
  clipboard current Copy/Hapus + tap-row-to-paste.

## Decisions (2026-11-28)

- User insists: "langsung buat apk jangan yang harus dibuat user di Android Studio".
- Keep XML/Kotlin/Groq/clipboard spec unchanged; deliver installable APK file.
