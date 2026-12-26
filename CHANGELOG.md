## Unreleased

### New
- Offline-Karten enthalten jetzt die Fahrspuren: Spurhinweise und die Spuren auf der Karte funktionieren dort auch ohne Netz. Lade dein Gebiet dafür einmal neu herunter.
  EN: Offline areas now include the lanes, so lane guidance and the lanes on the map work there without a signal. Download your area again to add them.

### Improved
- Fahrspuren in Städten: Sind an Kreuzungen, Ampeln und Kreisverkehren keine Pfeile eingetragen, zeigt die App die äußere Spur für deine Abbiegung und lässt Busspuren weg.
  EN: Lanes in towns: at junctions, traffic lights and roundabouts with no arrows mapped, the app shows the outside lane for your turn and leaves out bus lanes.

### Fixed
- Kreisverkehre auf Offline-Routen: Der Pfeil zeigt jetzt dorthin, wo du wirklich ausfährst. Bisher zeigte er bei der ersten Ausfahrt nach links.
  EN: Roundabouts on offline routes: the arrow now points the way you really leave. The first exit was shown going left.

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
