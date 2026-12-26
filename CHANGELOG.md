## Unreleased

### Improved
- Fahrtkarte: Wurde die Route aus deinen heruntergeladenen Karten berechnet, steht dort jetzt „Kein Live-Verkehr“. Bisher war die Zeit grün, als wäre die Straße frei.
  EN: Trip card: it now says "No live traffic" when a route was planned from your downloaded maps, instead of showing the time in green as if the roads were clear.
- Geländeschattierung: weicher und klarer, auch nachts gut zu sehen. Die Schatten sind nicht mehr fast schwarz.
  EN: Hill shading: softer and clearer, and visible at night too. The shadows no longer come out nearly black.

### Fixed
- Abbiegekarte: Die Ausfahrtnummer stand auf Deutsch und in anderen Sprachen doppelt da.
  EN: Turn card: in German and other languages the exit number was shown twice.
- Abbiegekarte: Die Ziele vom Ausfahrtsschild werden auf schmalen Bildschirmen nicht mehr neben der Straße abgeschnitten, sie stehen dann in einer eigenen Zeile.
  EN: Turn card: the places on the exit sign are no longer cut off beside the road on narrow screens, they get a line of their own.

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
