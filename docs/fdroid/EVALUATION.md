# F-Droid inclusion assessment (policy read 2026-12-01; nothing submitted)
Sources: f-droid.org/docs/Inclusion_Policy, /Submitting_to_F-Droid_Quick_Start_Guide.

| Requirement | Status |
|---|---|
| FLOSS license (Apache-2.0) | OK |
| No proprietary tracking/ads/GMS | OK (framework APIs only) |
| Public source, tags per release (`v<versionName>`) | OK: tag `v0.7.0-os-s2` |
| Upstream fastlane metadata (descriptions, screenshots, changelog `16.txt`) | Prepared in `fastlane/` (no icon.png yet: the launcher icon is a vector drawable) |
| FOSS build toolchain | Likely OK (JDK + Android SDK tools). Custom `build:` script, not Gradle: needs fdroidserver validation |
| Binary deps from source only | OK; the llama-server engine is NOT in the repo |
| Unique application ID | `app.guamp.deck` is not a domain the maintainer owns; the policy says IDs matching another domain may be rejected: **verify who owns guamp.app** |
| Active development >= 3 months, or proven users | **NOT MET**: first commit 2026-11; no external users yet |
| Author consent | Self-submitted, OK |
| Anti-features to declare | To review (broad permissions: MANAGE_EXTERNAL_STORAGE, RECORD_AUDIO, ACCESS_FINE_LOCATION used by optional tools) |
| Unique value vs. maintained launchers | Arguable; must be argued honestly |

**Verdict: do not submit yet.** The 3-month/users rule and the application-ID question are real blockers. Revisit around March 2027 with real users, and validate the metadata with `fdroid lint`/`fdroid build` locally first.
