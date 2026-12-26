## Unreleased

### Improved
- Gesperrte Abschnitte sind jetzt auch auf deiner Route schwarz-weiß gestrichelt, nicht nur auf der Verkehrskarte.
  EN: Closed stretches are now dashed black and white on your route too, not only on the traffic map.
- Der Schalter für kommende Tempolimits am Tacho ist jetzt in allen Sprachen der App übersetzt und heißt „Auch neben dem Tempo zeigen“.
  EN: The switch for coming speed limits by the speedometer is now translated into all of the app's languages and is called "Also show by your speed".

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
