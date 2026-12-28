## Unreleased

### New
- Tanken, Laden, Essen, Kaffee und Parken öffnen in Android Auto als Karte unten links (GitHub-Version): mit Entfernung, Umweg und Preis oder freien Ladesäulen. Antippen fügt einen Stopp hinzu, das nächste Abbiegen bleibt sichtbar.
  EN: Fuel, charging, food, coffee and parking open as a card at the bottom left in Android Auto (GitHub version), with the distance, the detour and the price or free chargers. Tap one to add it as a stop; your next turn stays in view.
- Häuser und Wahrzeichen, die deine Route verdecken, werden durchsichtig.
  EN: Buildings and landmarks that hide your route turn see-through.

### Improved
- Android Auto auf hohen Bildschirmen: größere Karten in einer Spalte links, das Tempo unten rechts.
  EN: Android Auto on tall screens: bigger cards in one column on the left, the speed at the bottom right.
- Straßennamen stehen nicht mehr auf der Routenlinie, und die Schilder der anderen Routen verdecken in Android Auto weder deinen Pfeil noch die Abbiegekarte.
  EN: Street names no longer sit on the route line, and in Android Auto the labels on other routes stay off your arrow and the turn card.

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
