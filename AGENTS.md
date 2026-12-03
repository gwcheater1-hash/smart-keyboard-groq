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

## Current state (2026-11-28)

Project source written but NOT a git repo and no GitHub token on device.
User explicitly wants the APK built directly here — no Android Studio step for them.
Build path now: local Gradle on Termux if wrapper/JDK/SDK work; otherwise cloud
build only after user supplies a token. Never ask the user to compile manually.

## Decisions (2026-11-28)

- User insists: "langsung buat apk jangan yang harus dibuat user di Android Studio".
- Keep XML/Kotlin/Groq/clipboard spec unchanged; deliver installable APK file.
- GitHub credentials absent (`~/.git-credentials` missing) — do not assume a token.
