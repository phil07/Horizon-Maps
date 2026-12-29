## Unreleased

### New
- Größe der Ortssymbole: Tankstellen, Supermärkte und andere Orte auf der Karte lassen sich größer oder kleiner stellen, für Handy und Android Auto getrennt. In den Einstellungen nach „Ortssymbole“ suchen.
  EN: Place icon size: make petrol stations, supermarkets and other places on the map bigger or smaller, separately for the phone and Android Auto. Search the settings for "Place icon size".

### Improved
- „Nach Lenkradseite“ bei der Abbiegekarte sagt jetzt dazu, auf welcher Seite die Karte landet.
  EN: By steering wheel for the turn card now says which side the card goes on.

### Fixed
- 3D-Pfeil und 3D-Auto bleiben gleich groß, wenn die Kartenschärfe unter 100 % steht. Bisher wurden sie dann größer.
  EN: The 3D arrow and car stay the same size with Map sharpness below 100%. They used to get bigger.
- Suche nach Updates im Offline-Modus: Die App nennt jetzt den Offline-Modus als Grund statt „keine Verbindung“.
  EN: Checking for updates in Offline mode: the app now names Offline mode as the reason instead of "no connection".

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
