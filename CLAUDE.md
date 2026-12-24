# Working with the owner of this repo

- Talk to the owner in German.
- Before building a feature, ask questions first, as multiple-choice questions with suggested answers to pick from (the AskUserQuestion tool), not as open questions in the text. Ask more of these rather than fewer.
- Do not use agents (subagents) for anything; do all the work directly.
- Push only to `main`, never to other branches.
- The app can be built and tested locally: install the Android SDK (compileSdk 36, build-tools 35, NDK 27, CMake 3.22.1) outside the repo and run Gradle in a copy of the project; there is no `gradlew`. If only JDK 21 is there, change `jvmToolchain(17)` in the copy only. Run the unit tests and both editions' builds before a push. CI (GitHub Actions, release-apk.yml) makes the published build, so check its result after each push.
- With every new version: check the original project (new commits and issues) and bring in what is new there, except its own live-traffic test, its Plus subscription and what only works in Great Britain. Then bring the README section "What this app adds" up to date, in English and in German.
- Never commit the signing keystore or any API key or token.
- Before every push to `main`, empty the `## Unreleased` section of CHANGELOG.md completely, then write new entries for the user-facing changes in that push only (German, with an `EN:` line each). The app's "What's new" card shows only what is in that section. The section must only hold the current changes; nothing from earlier pushes stays in it.

# The code base

- Since the rebuild the app is based on benbishop028-arch/Horizon-Maps (GPL-3.0), without its subscription. The app from before is commit `129325097996`; its own features are brought back step by step.
- The electric car's battery level from the car maker's widget (`EvWidget.kt`) must work in every version that is pushed.
- Battery use: `EvModel.kt` (the sums, no Android) and `EvEstimate.kt` (the live estimate and what it learns). There is only this one model.
- Settings of the app from before are converted in `SettingsMigration.kt`. A setting that is renamed, or changes its unit, goes there.
- Driver reports, the offline search files, the small search and road files (`SearchPieces`, `RoadPieces`) and the live chargers (`LiveChargers`, `LiveSquares`) and England's closures (`RoadEvents`) come from the servers of the original project (`REPORT_SERVER` and `SEARCH_FILES` in `app/build.gradle.kts`).
- `docs/datenschutz.md` is the privacy page linked from the Play Console and must stay at that path; GitHub Pages builds from `docs/`. Keep it and PRIVACY.md in step with the services the app contacts.
