## Unreleased

### Improved
- Der Hinweis auf eine neue Version sieht frischer aus und steht gleich unter der Suchleiste.
  EN: The notice about a new version has a fresher look and shows right under the search bar.
- Weihnachtsschmuck gibt es vom 1. bis 31. Dezember, Halloween vom 16. Oktober bis 1. November.
  EN: Christmas decorations run from 1 to 31 December, Halloween from 16 October to 1 November.

### Fixed
- Die App findet neue Versionen zuverlässiger. Klappt die Prüfung nicht, versucht sie es bald noch einmal und sagt nicht mehr, du seist auf dem neuesten Stand.
  EN: The app finds new versions more reliably. If a check fails, it tries again soon and no longer says you are up to date.
- 3D-Bäume hören in Wäldern nicht mehr in einem Kreis um dich herum auf, sondern werden zur Ferne hin weniger.
  EN: 3D trees in woods no longer stop in a circle around you. They thin out into the distance.

## 1.0.246 — 2026-10-28

### Improved in-app updates
- Show the installed and available app versions in the update prompt.
- Display release notes in the update prompt when the release provides them.
- Show download progress as a percentage and downloaded/total megabytes.
- Improve update failure messages, including checksum verification failures, timeouts, and cancellations.
- Only open the APK in a browser when the device has no download service, avoiding a browser fallback that could bypass checksum verification after other download failures.
- Keep update detection working if `version.json` is missing or malformed by falling back to the version number in the release title or notes.

## Historical versions

Earlier builds were published by replacing assets on the single `app` release. Their original release notes and assets may not be recoverable from GitHub Releases. The new versioned-release history starts with the first successful publish using this workflow.
