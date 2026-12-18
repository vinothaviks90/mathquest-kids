# MathQuest Kids — Test Report

Date: 2026-10-22 (America/Toronto)
Build: debug APK `ca.mathquest.kids` v1.0.0 (versionCode 1), minSdk 29,
targetSdk 35 — **built successfully and signature-verified** (APK Signature
Scheme v2). SHA-256:
`95d8a76ad8c148dd9c7b40a6472056da68afcf530f986500c944387d517df557`

## Executed and passed — JVM unit tests: 32 / 32

Run with JUnitCore on the exact compiled classes and classpath produced by
Gradle (`testDebugUnitTest`'s classpath). Gradle's own test-executor process
cannot start in this build sandbox (forked worker processes are blocked by
the environment), so the suite was executed directly — the same mechanism
used for the Expense Tracker build. On a normal machine,
`./gradlew testDebugUnitTest` runs them the standard way.

| Suite | Tests | Covers |
|---|---|---|
| GeneratorsTest | 10 | Addition/subtraction/multiplication answers re-derived from prompts across all groups/tiers/seeds; division exactness + remainder validity; every generator (16 skills × 3 groups × 5 tiers × 120 seeds) produces valid questions — correct choice count (3 for ages 5–6, 4 otherwise), unique distractors, in-range correct index, non-blank prompt/explanation/hint; fraction answers always proper; clock answers always match the drawn clock; Group A bounds stay small; generation is deterministic per seed |
| EngineTest | 13 | Mastery thresholds (volume + accuracy), tier rise/fall/hold rules, struggling detection, misconception threshold (3 repeats), spaced-practice recommendation ordering, star/XP/coin reward rules, non-shaming celebration copy, achievement thresholds + no double-unlock, placement scoring bands, placement plan shape |
| BackupAndCurriculumTest | 9 | Backup round-trip is lossless (incl. escaped nicknames); tampered, truncated, non-backup, profile-less and orphaned backups are all rejected; level ladders are consistent (5 per world, unique ids, id round-trip); sequential unlock chain; group world visibility; daily challenge is deterministic per date and differs next day |

### Defects found by the tests and fixed

The validity sweep caught a real class of bug: several generators could
return too few answer choices when a distractor collided with the correct
answer (equal-number comparisons, digit 0 in place value, perimeter ==
area rectangles, hour == minute clock faces, equivalent-fraction scaling).
Distractor pools were widened in the comparison, place-value, fractions,
decimals, geometry and time generators, and the shared choice builder now
defensively pads numeric distractors so the choice-count invariant holds
structurally. All 32 tests pass on the final code.

## Compiled but NOT executed — instrumented tests (androidTest)

`compileDebugAndroidTestKotlin` succeeds; the tests were **not run** because
no emulator or physical device is available in this environment:

- `NavigationSmokeTest` (Compose UI): splash → onboarding/map routing,
  onboarding reaches age selection.
- `ProgressRepositoryTest` (in-memory Room): duplicate completion events
  grant rewards exactly once; attempts update mastery/tier; profile reset
  clears progress.

Run them with `./gradlew connectedAndroidTest` on a device/emulator.

## Not verified in this environment

- On-device gameplay, TTS narration output, synthesized music playback,
  WorkManager scheduling, and DataStore/Room behaviour on a real device —
  the code paths are compiled and unit-covered where they are pure, but no
  emulator was available for runtime verification.
- The debug APK is debug-signed (personal/testing use). A Play Store
  release needs a signed AAB built with your own keystore — see
  `RELEASE-GUIDE.md`.

## Build environment notes (for reproducibility)

- The sandbox blocks Gradle's forked worker processes. Two project choices
  keep the build worker-free and are safe defaults anywhere: Room generates
  Kotlin implementations (`room.generateKotlin=true`), and dependency
  injection uses a manual `AppContainer` (constructor injection) instead of
  a Java-generating DI framework — so no Java sources are generated and the
  javac worker is never needed. The Gradle daemon itself was also
  occasionally killed by the sandbox's memory limits; builds were retried
  until Gradle's incremental state converged (final: BUILD SUCCESSFUL,
  assembleDebug + unit-test compilation + androidTest compilation).
- Dependencies were resolved from Google Maven / Maven Central (the
  sandbox required a local mirror; a normal build downloads them directly).
