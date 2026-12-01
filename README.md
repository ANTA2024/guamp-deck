# GUAMP//DECK

A tiny, dependency-free native Android launcher plus the scripts used to build, install, measure and
verify it **without Gradle**. Offline-first, no ads, no trackers. Documentation is mostly in Spanish
(see `README.es.md` and `docs/`); this page is the English entry point.

> **Status: early / experimental. Source snapshot = v0.7.0-os-s2. Single maintainer, single tested device.**
> No external users, downloads or contributors yet. Not audited to a release standard
> (independent adversarial audit of v0.2.0 scored 56/100; high findings fixed, not re-audited — `docs/AUDITORIA.md`).

## Screenshots (real device, moto g(9) play, Android 11; UI text is in Spanish)
| Home | Tools | Diagnostics | Lab |
|---|---|---|---|
| <img src="docs/screenshots/90-home.png" width="200"> | <img src="docs/screenshots/96-tools.png" width="200"> | <img src="docs/screenshots/48-diag-v4.png" width="200"> | <img src="docs/screenshots/07-lab-nodo.png" width="200"> |

The full capture set from development is not published; older docs that mention `evidence/` refer to it.

## What is in here
| Part | Where | State |
|---|---|---|
| Launcher app (Java, ~4.6k lines, `minSdk 24`, `targetSdk 30`, only the Android framework) | `app/` | Works on the one tested device |
| Gradle-free build script (aapt2 + javac + d8 + zipalign + apksigner) | `tools/build.sh` | Reproducible build verified on Windows + Git Bash + JDK 21 |
| F-Droid APK fetcher with SHA-256 check against the official index | `tools/fdroid_pick.py` | 18 lines; used for 9 APKs |
| ADB baseline / benchmark scripts (cold-start, memory, thermal, FPS) | `tools/baseline.sh`, `perf.py`, `emubench.py` | Used on the tested device; interleaved sampling |
| Test logs and 4 representative screenshots | `docs/PRUEBAS.md`, `docs/bench/`, `docs/screenshots/` | Real device; the full capture set is not published |

## Install
**No APK is published yet.** A public build (application ID `io.github.anta2024.guampdeck`, signed with a dedicated key, SHA-256 published) will be attached to a release only after it is validated on a real device. Until then, build it yourself (below) and `adb install -r out/guamp-deck.apk`. A download button will appear here once a validated APK exists.
The public variant installs side by side with the maintainer's personal build (`app.guamp.deck`).

## Go back to your previous launcher
GUAMP//DECK only becomes the home app if you choose it. To revert: Android Settings → Apps → Default apps → Home app → select your previous launcher, or uninstall GUAMP//DECK. (Home-role selection/restore is described in `docs/os/`; it has not been validated on devices other than the tested one.)

## Report problems / compatibility
Use [Issues](https://github.com/ANTA2024/guamp-deck/issues) (templates included) or [Discussions](https://github.com/ANTA2024/guamp-deck/discussions). Compatibility reports on other devices are the most useful contribution right now.

## Build
Requirements: JDK 17+ (tested with 21), Android SDK with `platforms/android-30` and `build-tools/35.0.0`, bash.
```bash
export ANDROID_SDK=/path/to/android-sdk
tools/build.sh            # -> out/guamp-deck.apk (signed with a throwaway debug key it creates in keys/)
adb install -r out/guamp-deck.apk
```
Public variant: `APP_ID=io.github.anta2024.guampdeck tools/build.sh`. Use your own key with `KEYSTORE=/path/my.jks KS_PASS=... tools/build.sh`. Never commit keystores (`keys/` is git-ignored).
The default debug key uses the well-known password `android` and must not be used for distribution.

## About APK size
The 37 KB figure in older notes was **v0.3.0** (8 source files). This snapshot (v0.7.0-os-s2, 21 source files, more modules and permissions) builds to ~103 KB.
The `classes.dex` built from a clean clone is byte-identical to the one in the maintainer's v0.7.0-os-s2 release APK.
That original APK is ~8.4 MB because it also bundles a self-compiled `llama-server` (arm64) for the optional on-device AI; **it is not in this repo** (see `docs/INTELLIGENCE.md`).
Defaults are `VERSION=0.7.0-os-s2`, `VERSION_CODE=16` (env vars override).

## Validation status
Automated/ADB checks and screenshots are logged in `docs/PRUEBAS.md`. The physical acceptance checklist for rc5 (`docs/ACEPTACION-RC5.md`: touch, audio, cameras, GPS, OTG, microSD, gamepad, battery life, 72 h stability, TalkBack, AI models) is **entirely PENDING**. Treat those features as unverified.

## Measured (v0.3.0 numbers; not re-measured for this snapshot; single device, see `docs/medidas-v0.3.0.txt`)
| | GUAMP//DECK v0.3.0 | Stock Motorola launcher |
|---|---|---|
| PSS memory on home | 23.7–28.3 MB | 49.5 MB |
| Cold start (`am start -W`, 5 samples) | 238–375 ms | 630–676 ms |
Measurements vary between runs; no precision better than ±100 ms is claimed. Not a general benchmark.

## Compatibility (only what was actually tested)
| Device | Android | Result |
|---|---|---|
| Motorola moto g(9) play (XT2083-1) | 11 | Tested, see `docs/PRUEBAS.md` |
| Anything else | — | **Untested.** Builds target API 24+, but nothing else is claimed |

## Known limitations
- Not a full launcher: no app drawer, widgets or recents (search covers apps).
- Several modules assume apps such as KOReader, Kiwix, VLC, RetroArch or Termux; shortcuts are shown as unavailable if missing.
- Some documents record device-specific experiments (LineageOS, recovery). They are notes, not guarantees for other devices; flashing can brick a phone.
- Build script tested on Windows (Git Bash) only; Linux/macOS paths are handled but unverified.
- No automated unit tests yet; verification is ADB/screenshot based.
- Parts of the code and documentation were produced with AI assistance and reviewed by the maintainer.

## Roadmap (realistic)
1. Verify the build on Linux and in CI. 2. Add a few JVM tests for pure logic. 3. Translate key docs to English.
4. Extract `fdroid_pick.py` and the bench scripts into documented standalone tools if anyone needs them.

## Contributing, security, license
See `CONTRIBUTING.md`, `SECURITY.md`, `CHANGELOG.md`. Licensed under **Apache-2.0** (`LICENSE`, `NOTICE`).
