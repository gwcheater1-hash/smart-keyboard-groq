GOAL: Android IME keyboard (Kotlin + XML) with Groq AI, build APK in cloud, publish a public download link.

Plan source: user spec in conversation (fixed file tree, tech stack, features). No separate PRD needed — spec is the PRD.

- [x] 1. Check deployment tools/credentials on device
- [x] 2. Write complete Gradle project + GitHub Actions workflow
- [x] 3. Write all Kotlin sources (IME, AI, clipboard, settings)
- [x] 4. Write all XML layouts/resources (all strings in strings.xml)
- [x] 5. Static verification: 22 XML files parse, 0 missing resource refs, 42/42 required files present
- [ ] 6. Obtain GitHub token (not saved on device), push repo
- [ ] 7. Watch GitHub Actions build to green, fix errors if any
- [ ] 8. Publish GitHub Release + give public APK download link

Key decisions:
- Deployment path: OPSI 5 (GitHub Actions -> GitHub Releases) — public repo, debug APK, no signing keystore needed for install.
- No local build: no JDK/Gradle on phone; cloud build only.
- Wrapper JAR not committed (unverifiable binary); workflow uses setup-gradle with Gradle 8.7.
- Sheets are in-panel overlays inside the IME view (no SYSTEM_ALERT_WINDOW permission).
- AGP 8.3.0 / Gradle 8.7 / Kotlin 1.9.22 / JVM 17 / minSdk 26 / targetSdk 34.

NOW: step 6 — need GitHub token to push and trigger the cloud build. All source is written and statically verified.
