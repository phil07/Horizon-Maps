## Unreleased

### New
- Japan: Mit TomTom-Schlüssel plant die App dort jetzt über TomToms neueren Dienst, mit Live-Verkehr und Straßennamen in lateinischer Schrift, soweit vorhanden. Klappt das mit deinem Schlüssel nicht, plant sie wie bisher auf den Straßen von OpenStreetMap.
  EN: Japan: with a TomTom key, trips there are now planned with TomTom's newer service, with live traffic and road names in Latin letters where there are any. If that doesn't work with your key, they are planned on OpenStreetMap's roads as before.

### Fixed
- Routen zu einem Flughafen führen jetzt zuverlässig zur Straße vor dem Terminal, beim Parkplatz und Eingang. Bisher konnten sie auf der falschen Seite der Landebahn enden. Das geht für über 3400 Flughäfen und auch ohne Empfang.
  EN: Routes to an airport now reliably go to the road in front of the terminal, by the car park and entrance. They could end on the wrong side of the runway before. This works for more than 3,400 airports, also with no signal.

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
