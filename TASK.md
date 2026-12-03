GOAL: Android IME keyboard (Kotlin + XML) with Groq AI, build APK in cloud, publish a public download link.

Plan source: user spec in conversation (fixed file tree, tech stack, features). No separate PRD needed — spec is the PRD.

- [x] 1. Check deployment tools/credentials on device
- [x] 2. Write complete Gradle project + GitHub Actions workflow
- [x] 3. Write all Kotlin sources (IME, AI, clipboard, settings)
- [x] 4. Write all XML layouts/resources (all strings in strings.xml)
- [x] 5. Static verification: 22 XML files parse, 0 missing resource refs, 42/42 required files present
- [x] 6. Push repo to GitHub (token saved in ~/.git-credentials)
- [x] 7. Watch GitHub Actions build to green (fixed: setup-android v3 'tools' failure -> sdkmanager; streamChat ResponseBody .body())
- [x] 8. Publish GitHub Release + give public APK download link
- [x] 9. Diagnose launch crash without adb (no root/DUMP): DEX classes verified, theme chain valid, no native libs
- [x] 10. Harden startup: plain Activity launcher, disable androidx.startup initializers, safe prefs/clipboard, crash logger
- [x] 11. Bump AndroidX libs + versionCode 2 / versionName 1.1, push, watch build 4 green
- [x] 12. Publish APK build 4 release link

Key decisions:
- Deployment path: OPSI 5 (GitHub Actions -> GitHub Releases) — public repo, debug APK, no signing keystore needed for install.
- Repo: https://github.com/gwcheater1-hash/smart-keyboard-groq (public).
- No local build: no JDK/Gradle on phone; cloud build only.
- Wrapper JAR not committed (unverifiable binary); workflow uses setup-gradle with Gradle 8.7.
- Sheets are in-panel overlays inside the IME view (no SYSTEM_ALERT_WINDOW permission).
- AGP 8.3.0 / Gradle 8.7 / Kotlin 1.9.22 / JVM 17 / minSdk 26 / targetSdk 34.
- 2026-12-03 fixes: removed Termux aapt2 path from gradle.properties (CI break), added 1x
  network retry (test/stream), clipboard current Copy/Hapus + tap-row-to-paste,
  AI button checks key and routes to Settings, timeouts 30s.

NOW: build 4 green (commit 90ab1bd). APK v1.1 at
https://github.com/gwcheater1-hash/smart-keyboard-groq/releases/download/apk-4/smart-keyboard-groq.apk
If it still crashes, crash handler writes `Download/smartkeyboard-crash.txt`; read it and patch root cause.
