## Unreleased

### Improved
- Der schmale Fahrtbalken zeigt jetzt auch Blitzer (rot) sowie Baustellen und Störungen (gelb) als kleine Punkte, am Handy und in Android Auto.
  EN: The slim route bar now also shows cameras (red) and roadworks and incidents (amber) as small dots, on the phone and in Android Auto.

### Fixed
- Ampeln auf der Karte zeigen an Kreuzungen in die richtige Richtung: zum Verkehr, für den sie gelten.
  EN: Traffic lights on the map face the right way at junctions: towards the traffic they are for.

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
