## Unreleased

### New
- Falsche Route gemeldet: Beim Melden eines Kartenfehlers führt ein Knopf zu TomTom, wenn du mit deinem Schlüssel fährst.
  EN: Wrong route: when you report a map mistake, a button takes you to TomTom if you drive with your own key.
- Kleines Offline-Gebiet für Aruba, Bonaire, Curaçao, Sint Maarten, Saba und Statia. Zum Herunterladen steht es bereit, sobald die Dateien veröffentlicht sind.
  EN: A small offline area for Aruba, Bonaire, Curaçao, Sint Maarten, Saba and Statia. It can be downloaded once its files are published.

### Fixed
- Routen enden an der Straße, die in der Adresse steht, und nicht mehr an der Straße dahinter. Das gilt auch für Zwischenstopps und für den Start von zu Hause oder einem gespeicherten Ort.
  EN: Routes end on the street in the address, not on the road behind it. The same goes for stops, and for starting from home or a saved place.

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
